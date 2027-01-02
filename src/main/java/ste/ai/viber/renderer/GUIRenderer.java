/*
 * Copyright 2026 the original author or authors from the Viber project
 * (https://stefanofornari.github.io/viber).
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package ste.ai.viber.renderer;

import ste.ai.viber.util.StartupTrace;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;

import ste.ai.viber.persistence.ChatColumns;
import ste.lazyjava.safe.Safe;
import ste.llm.chat.model.Chat;
import ste.llm.chat.model.ChatMessage;
import ste.llm.chat.model.Conversation;


/**
 * GUI implementation of {@link Renderer}.
 *
 * <p>This renderer is a {@link ChatCanvas} that shows one column per chat. It never creates or shows a {@link javafx.stage.Stage};
 * the host application is responsible for embedding the root node returned by {@link #getRoot()}
 * into its own scene graph.</p>
 *
 * <p>Rendering semantics:</p>
 * <ul>
 *     <li>{@link #render(Conversation)} clears any previously rendered conversation and
 *         renders all chats as columns.</li>
 *     <li>{@link #render(Chat)} appends a new column containing the given chat to the
 *         existing conversation.</li>
 *     <li>{@link #render(ChatMessage)} appends the message to the current (last) chat.
 *         Consecutive messages of the same type are grouped into a single pane;
 *         a different type starts a new pane.</li>
 * </ul>
 */
public class GUIRenderer extends ChatCanvas implements Renderer, ChatColumns, Safe {

    private final ConversationPaneController conversationPaneController;
    private MessageOrder messageOrder = MessageOrder.NEWEST_AT_BOTTOM;
    private StoryLinks storyLinks;
    private final ReadOnlyBooleanWrapper selectedChatLoading = new ReadOnlyBooleanWrapper(this, "selectedChatLoading");
    private final ChatLoader loader = new ChatLoader(this::updateLoading);
    // saved chats not rendered yet
    private final Set<Chat> restored = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Chat> restoredCollapsed = Collections.newSetFromMap(new IdentityHashMap<>());

    public GUIRenderer() {
        this.conversationPaneController = new ConversationPaneController(this);
        // expanding a chat lets it load
        onChange(() -> {
            loader.wake();
            updateLoading();
        });
        getStylesheets().add(getClass().getResource("/ste/ai/viber/ui/viber.css").toExternalForm());
        getStyleClass().add("root");
    }

    /**
     * Configures the forget hook used for chats rendered after this call.
     * The handler should return {@code true} only after discarding the chat, which allows its tab
     * to close; returning {@code false} leaves the chat open.
     *
     * @param forgetHandler handler that discards a chat and reports whether it succeeded
     */
    public void forgetHandler(Predicate<Chat> forgetHandler) {
        requireNonNull(forgetHandler, "forgetHandler");
        conversationPaneController.forgetHandler(forgetHandler);
    }

    /**
     * Shows the story codes in messages as links, for the chats rendered after
     * this call. Without it there are no links.
     *
     * @param storyLinks where to find and how to open the stories
     */
    public void storyLinks(StoryLinks storyLinks) {
        requireNonNull(storyLinks, "storyLinks");
        this.storyLinks = storyLinks;
    }

    /**
     * Shows or hides the activity ring in the tab of a chat, to tell the user whether a
     * communication is ongoing in it.
     *
     * @param chat the chat
     * @param active true while a communication is ongoing, false when idle
     */
    public void communicating(Chat chat, boolean active) {
        requireNonNull(chat, "chat");
        Platform.runLater(() -> conversationPaneController.communicating(chat, active));
    }

    /**
     * Returns where the most recent message of each chat is shown. Defaults to
     * {@link MessageOrder#NEWEST_AT_BOTTOM}.
     *
     * @return the order of the message panes
     */
    public MessageOrder messageOrder() {
        return messageOrder;
    }

    /**
     * Sets where the most recent message of each chat is shown, for the open
     * chats and for the ones rendered afterwards.
     *
     * @param messageOrder the order of the message panes
     */
    public void messageOrder(MessageOrder messageOrder) {
        requireNonNull(messageOrder, "messageOrder");
        this.messageOrder = messageOrder;
        Platform.runLater(() -> conversationPaneController.messageOrder(messageOrder));
    }

    ChatPaneController controllerOf(ChatColumn column) {
        return conversationPaneController.controllerOf(column);
    }

    Chat chatOf(ChatColumn column) {
        return conversationPaneController.chatOf(column);
    }

    /**
     * @param chat the chat, may be null
     * @return the JavaFX view of the token usage of the chat, or null if chat is null
     */
    public ste.ai.viber.usage.ChatUsage usageOf(Chat chat) {
        return conversationPaneController.usageOf(chat);
    }

    /**
     * Returns whether a communication is currently ongoing for the given chat.
     *
     * @param chat the chat to check
     * @return true if the chat is currently communicating
     */
    public boolean isCommunicating(Chat chat) {
        return conversationPaneController.isCommunicating(chat);
    }

    /**
     * Returns the {@link Chat} associated with the currently selected tab, or
     * {@code null} if no tab is selected or the selected tab has no associated chat
     * (e.g. an empty placeholder tab).
     *
     * @return the selected chat, or {@code null}
     */
    public Chat selectedChat() {
        return conversationPaneController.selectedChat();
    }

    @Override
    public List<ChatState> chatStates() {
        final List<ChatState> states = new ArrayList<>();
        for (ChatColumn column : chats()) {
            safe(conversationPaneController.chatOf(column), (chat) -> states.add(new ChatState(chat, column.collapsedByUser())));
        }
        return states;
    }

    /**
     * Tells whether the pane showing a message of the given chat is expanded.
     *
     * @param chat the chat
     * @param message one of its messages
     * @return whether its pane is expanded, empty if the message has no pane
     */
    public java.util.Optional<Boolean> messageExpanded(final Chat chat, final ChatMessage message) {
        for (ChatColumn column : chats()) {
            if (conversationPaneController.chatOf(column) == chat) {
                return conversationPaneController.controllerOf(column).messagePaneExpanded(message);
            }
        }
        return java.util.Optional.empty();
    }

    /**
     * Collapses all the message panes of the given chat except its first
     * prompt, as for a chat restored at startup.
     *
     * @param chat the chat
     */
    public void collapseMessages(final Chat chat) {
        for (ChatColumn column : chats()) {
            if (conversationPaneController.chatOf(column) == chat) {
                conversationPaneController.controllerOf(column).collapseAllBut(chat.prompt());
            }
        }
    }

    /**
     * Collapses or expands the column of the given chat, if it is shown.
     *
     * @param chat the chat
     * @param collapsed true to collapse it
     */
    public void collapse(final Chat chat, final boolean collapsed) {
        for (ChatColumn column : chats()) {
            if (conversationPaneController.chatOf(column) == chat) {
                column.collapsed(collapsed);
            }
        }
    }

    /**
     * Declares chats as restored from storage, before they are rendered: they
     * show only their first prompt expanded, and the collapsed ones are loaded
     * only when expanded.
     *
     * @param chats the restored chats
     * @param collapsed those among them to show collapsed
     */
    public void restoring(final Collection<Chat> chats, final Collection<Chat> collapsed) {
        requireNonNull(chats, "chats");
        requireNonNull(collapsed, "collapsed");
        restored.addAll(chats);
        restoredCollapsed.addAll(collapsed);
    }

    /** @return true while the selected chat is still being loaded */
    public ReadOnlyBooleanProperty selectedChatLoadingProperty() {
        return selectedChatLoading.getReadOnlyProperty();
    }

    private void updateLoading() {
        selectedChatLoading.set(conversationPaneController.loading(activeChat()));
    }

    /**
     * Opens a new empty chat column and selects it, so
     * that the next chat goes there.
     */
    public void newChat() {
        Platform.runLater(() -> {
            renderEmptyChat();
            conversationPaneController.selectLast();
            conversationPaneController.centerLast();
        });
    }

    @Override
    public void render(Conversation conversation) {
        requireNonNull(conversation, "conversation");
        Platform.runLater(() -> {
            StartupTrace.mark("building chats");
            // Remove all previously rendered chats before rendering the new conversation
            loader.clear();
            conversationPaneController.clear();

            int index = 1;
            for (Chat chat : conversation.chats()) {
                renderChat(chat, index);
                index++;
            }

            if (conversation.chats().isEmpty()) {
                renderEmptyChat();
            }

            if (!conversation.chats().isEmpty()) {
                conversationPaneController.selectLast();
            }
            StartupTrace.mark("chat columns built");
        });
    }

    @Override
    public void render(Chat chat) {
        requireNonNull(chat, "chat");
        Platform.runLater(() -> {
            // Append a new column for the chat to the existing conversation
            int index = conversationPaneController.getChatCount() + 1;
            renderChat(chat, index);
        });
    }

    @Override
    public void render(ChatMessage message) {
        requireNonNull(message, "message");
        Platform.runLater(() -> {
            // Append the message to the current (last) chat
            ChatPaneController chatController = conversationPaneController.getLastChatController();
            if (chatController != null) {
                chatController.appendMessage(message);
            }
        });
    }

    /**
     * Appends a message to the tab associated with the given chat.
     *
     * @param chat the chat receiving the message
     * @param message the message to append
     */
    public void render(Chat chat, ChatMessage message) {
        requireNonNull(chat, "chat");
        requireNonNull(message, "message");
        Platform.runLater(() -> conversationPaneController.appendMessage(chat, message));
    }

    /**
     * Creates the chat UI node and populates it with the chat's messages,
     * then registers it as a tab in the conversation pane.
     */
    private void renderChat(Chat chat, int index) {
        try {
            ChatPaneView chatPane = loadChatPane();

            final ChatPaneController controller = chatPane.controller();
            conversationPaneController.addChat(chatPane.node(), titleOf(chat, index), chat, controller);
            final ChatColumn column = chats().stream()
                .filter((c) -> conversationPaneController.chatOf(c) == chat).findFirst().orElseThrow();
            if (restored.remove(chat)) {
                controller.expandOnly(chat.prompt());
            }
            if (restoredCollapsed.remove(chat)) {
                column.collapsed(true);
            }
            controller.load(chat.messages());
            loader.add(controller, () -> !column.collapsed(), () -> !chats().contains(column));
            updateLoading();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private String titleOf(Chat chat, int index) {
        final String text = chat.prompt().content();
        final String line = text == null ? "" : text.strip().lines().findFirst().orElse("");
        if (line.isBlank()) {
            return "Chat " + index;
        }
        return line.length() > 40 ? line.substring(0, 40) + "…" : line;
    }

    private void renderEmptyChat() {
        try {
            ChatPaneView chatPane = loadChatPane();
            conversationPaneController.addEmptyChat(chatPane.node(), "New chat", chatPane.controller());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private ChatPaneView loadChatPane() throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("ChatPane.fxml"));
        Parent chatNode = loader.load();
        final ChatPaneController controller = loader.getController();
        controller.autoHeight();
        controller.messageOrder(messageOrder);
        controller.storyLinks(storyLinks);
        return new ChatPaneView(chatNode, controller);
    }

    private record ChatPaneView(Parent node, ChatPaneController controller) {
    }
}
