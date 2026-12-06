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

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.function.Predicate;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.TabPane;

import ste.lazyjava.safe.Safe;
import ste.llm.chat.model.Chat;
import ste.llm.chat.model.ChatMessage;
import ste.llm.chat.model.Conversation;

import static ste.lloop.Loop.on;

/**
 * GUI implementation of {@link Renderer}.
 *
 * <p>This renderer manages an internal JavaFX component tree loaded from
 * {@code ConversationPane.fxml}. It never creates or shows a {@link javafx.stage.Stage};
 * the host application is responsible for embedding the root node returned by {@link #getRoot()}
 * into its own scene graph.</p>
 *
 * <p>Rendering semantics:</p>
 * <ul>
 *     <li>{@link #render(Conversation)} clears any previously rendered conversation and
 *         renders all chats as tabs.</li>
 *     <li>{@link #render(Chat)} appends a new tab containing the given chat to the
 *         existing conversation.</li>
 *     <li>{@link #render(ChatMessage)} appends the message to the current (last) chat.
 *         Consecutive messages of the same type are grouped into a single pane;
 *         a different type starts a new pane.</li>
 * </ul>
 */
public class GUIRenderer extends TabPane implements Renderer, Safe {

    private final ConversationPaneController conversationPaneController;

    public GUIRenderer() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("ConversationPane.fxml"));
        loader.setRoot(this);
        try {
            loader.load();
            this.conversationPaneController = loader.getController();
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to initialize GUIRenderer", e);
        }
        getStylesheets().add(getClass().getResource("/ste/ai/viber/ui/viber.css").toExternalForm());
        getStyleClass().add("root");
    }

    /**
     * Configures the archive hook used for chats rendered after this call.
     * The handler should return {@code true} only after retaining the chat, which allows its tab
     * to close; returning {@code false} leaves the tab open.
     *
     * @param archiveHandler handler that retains a chat and reports whether it succeeded
     */
    public void archiveHandler(Predicate<Chat> archiveHandler) {
        requireNonNull(archiveHandler, "archiveHandler");
        conversationPaneController.archiveHandler(archiveHandler);
    }

    /**
     * Configures the forget hook used for chats rendered after this call.
     * The handler should return {@code true} only after discarding the chat, which allows its tab
     * to close; returning {@code false} leaves the tab open.
     *
     * @param forgetHandler handler that discards a chat and reports whether it succeeded
     */
    public void forgetHandler(Predicate<Chat> forgetHandler) {
        requireNonNull(forgetHandler, "forgetHandler");
        conversationPaneController.forgetHandler(forgetHandler);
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

    /**
     * Opens a new empty chat tab (unless one is already waiting) and selects it, so
     * that the next chat goes there.
     */
    public void newChat() {
        Platform.runLater(() -> {
            if (!conversationPaneController.hasEmptyChat()) {
                renderEmptyChat();
            }
            conversationPaneController.selectLast();
        });
    }

    @Override
    public void render(Conversation conversation) {
        requireNonNull(conversation, "conversation");
        Platform.runLater(() -> {
            // Remove all previously rendered chats before rendering the new conversation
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
        });
    }

    @Override
    public void render(Chat chat) {
        requireNonNull(chat, "chat");
        Platform.runLater(() -> {
            // Append a new tab for the chat to the existing conversation
            int index = conversationPaneController.getChatCount() + 1;
            renderChat(chat, index);
            conversationPaneController.selectLast();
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

            on(chat.messages()).loop((message) -> {
                chatPane.controller().appendMessage(message);
            });

            conversationPaneController.addChat(chatPane.node(), "Chat " + index, chat, chatPane.controller());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void renderEmptyChat() {
        try {
            ChatPaneView chatPane = loadChatPane();
            conversationPaneController.addEmptyChat(chatPane.node(), "Chat 1", chatPane.controller());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private ChatPaneView loadChatPane() throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("ChatPane.fxml"));
        Parent chatNode = loader.load();
        return new ChatPaneView(chatNode, loader.getController());
    }

    private record ChatPaneView(Parent node, ChatPaneController controller) {
    }
}
