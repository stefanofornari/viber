package ste.ai.viber.renderer;

import java.util.Map;
import ste.ai.viber.usage.ChatUsage;
import ste.ai.viber.usage.ContextWindows;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.function.Predicate;
import java.util.logging.Logger;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import ste.lazyjava.safe.Safe;
import ste.llm.chat.model.Chat;
import ste.llm.chat.model.ChatMessage;

/**
 * Keeps track of the chats shown on a {@link ChatCanvas}: which model chat and
 * which chat pane belong to which column, which chats are communicating, and
 * what happens when a chat is forgotten.
 */
public class ConversationPaneController implements Safe {

    private static final Logger LOG = Logger.getLogger(ConversationPaneController.class.getName());
    private static final ButtonType FORGET_BUTTON = new ButtonType("Forget", ButtonBar.ButtonData.OK_DONE);

    private record ChatEntry(Chat chat, ChatPaneController controller) {
    }

    private final ChatCanvas canvas;
    private Predicate<Chat> forgetHandler;
    private final Set<Chat> communicating = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<Chat, ChatUsage> usages = new IdentityHashMap<>();
    private final ContextWindows contextWindows = new ContextWindows();

    /**
     * @param canvas the canvas that shows the chats
     */
    public ConversationPaneController(ChatCanvas canvas) {
        requireNonNull(canvas, "canvas");
        this.canvas = canvas;
    }

    public void addChat(Node chatNode, String title, Chat chat, ChatPaneController chatController) {
        // the first prompt of an empty chat goes to the active empty chat, if any
        ChatCanvas.ChatColumn column = canvas.activeChat();
        if (column == null || chatOf(column) != null) {
            column = canvas.addChat(title, chatNode);
        } else {
            column.title(title);
            column.content(chatNode);
        }
        column.data(new ChatEntry(chat, chatController));
        setUp(column, chat);
        canvas.select(column);
    }

    public void addEmptyChat(Node chatNode, String title, ChatPaneController chatController) {
        final ChatCanvas.ChatColumn column = canvas.addChat(title, chatNode);
        column.data(new ChatEntry(null, chatController));
        setUp(column, null);
        canvas.select(column);
    }

    private void setUp(ChatCanvas.ChatColumn column, Chat chat) {
        column.messageOrder(controllerOf(column).messageOrder());
        column.busy(chat != null && communicating.contains(chat));
        column.onForget(() -> confirmForget(chat, column));
        safe(usageOf(chat), usage -> showContext(column, usage));
    }

    // the bar follows the usage of the chat while the column shows it
    private void showContext(ChatCanvas.ChatColumn column, ChatUsage usage) {
        final Runnable refresh = () -> {
            if (column.data() instanceof ChatEntry entry && usages.get(entry.chat()) == usage) {
                column.context(usage.contextFraction(), usage.contextText());
            }
        };
        usage.contextTextProperty().addListener((o, was, now) -> refresh.run());
        usage.contextFractionProperty().addListener((o, was, now) -> refresh.run());
        refresh.run();
    }

    /**
     * Returns the JavaFX view of the token usage of a chat, created the first
     * time it is asked and kept while the chat is not forgotten.
     *
     * @param chat the chat, may be null
     * @return the usage of the chat, or null if chat is null
     */
    public ChatUsage usageOf(Chat chat) {
        return (chat == null) ? null : usages.computeIfAbsent(chat, c -> new ChatUsage(c, contextWindows));
    }

    /**
     * Shows or hides the activity ring of the given chat. The state is
     * remembered, so that it is kept if the chats are rebuilt.
     *
     * @param chat the chat whose communication state changed
     * @param active true while a communication is ongoing
     */
    void communicating(Chat chat, boolean active) {
        if (active) {
            communicating.add(chat);
        } else {
            communicating.remove(chat);
        }
        for (ChatCanvas.ChatColumn column : canvas.chats()) {
            if (chatOf(column) == chat) {
                column.busy(active);
            }
        }
    }

    /**
     * Appends a message to the column that owns the supplied chat.
     *
     * @param chat the chat receiving the message
     * @param message the message to append
     */
    void appendMessage(Chat chat, ChatMessage message) {
        for (ChatCanvas.ChatColumn column : canvas.chats()) {
            if (chatOf(column) == chat) {
                controllerOf(column).appendMessage(message);
                return;
            }
        }
        LOG.warning("No chat found for a received message");
    }

    /**
     * Returns whether a communication is currently ongoing for the given chat.
     *
     * @param chat the chat to check
     * @return true if the chat is currently communicating
     */
    public boolean isCommunicating(Chat chat) {
        return chat != null && communicating.contains(chat);
    }

    void forgetHandler(Predicate<Chat> forgetHandler) {
        this.forgetHandler = forgetHandler;
    }

    private void confirmForget(Chat chat, ChatCanvas.ChatColumn column) {
        Alert confirmation = new Alert(
            Alert.AlertType.CONFIRMATION,
            "This conversation will be completely discarded. This action cannot be undone.",
            FORGET_BUTTON,
            ButtonType.CANCEL
        );
        confirmation.setTitle("Forget chat");
        confirmation.setHeaderText(null);
        confirmation.getDialogPane().getStyleClass().add("dialog-pane");
        confirmation.getDialogPane().getStylesheets().add(
            getClass().getResource("/ste/ai/viber/ui/viber.css").toExternalForm());
        if (canvas.getScene() != null && canvas.getScene().getWindow() != null) {
            confirmation.initOwner(canvas.getScene().getWindow());
        }
        confirmation.setOnHidden(event -> {
            if (FORGET_BUTTON.equals(confirmation.getResult())
                && (chat == null || forgetHandler == null || forgetHandler.test(chat))) {
                canvas.remove(column);
                safe(usages.remove(chat), ChatUsage::dispose);
            }
        });
        confirmation.show();
    }

    public void selectLast() {
        if (!canvas.chats().isEmpty()) {
            canvas.select(canvas.chats().getLast());
        }
    }

    /** Scrolls the canvas so that the last chat is in the middle. */
    public void centerLast() {
        if (!canvas.chats().isEmpty()) {
            canvas.center(canvas.chats().getLast());
        }
    }

    public void clear() {
        canvas.clear();
    }

    public int getChatCount() {
        return (int) canvas.chats().stream().filter(column -> chatOf(column) != null).count();
    }

    public Chat selectedChat() {
        final ChatCanvas.ChatColumn active = canvas.activeChat();
        return active == null ? null : chatOf(active);
    }

    public ChatPaneController getLastChatController() {
        return canvas.chats().isEmpty() ? null : controllerOf(canvas.chats().getLast());
    }

    /**
     * Applies the given message order to every open chat.
     *
     * @param messageOrder the order of the message panes
     */
    void messageOrder(MessageOrder messageOrder) {
        for (ChatCanvas.ChatColumn column : canvas.chats()) {
            controllerOf(column).messageOrder(messageOrder);
            column.messageOrder(messageOrder);
        }
    }

    // safe to call for no column, or one still being set up
    boolean loading(ChatCanvas.ChatColumn column) {
        return column != null && column.data() instanceof ChatEntry entry && entry.controller().loading();
    }

    Chat chatOf(ChatCanvas.ChatColumn column) {
        return column.data() instanceof ChatEntry entry ? entry.chat() : null;
    }

    ChatPaneController controllerOf(ChatCanvas.ChatColumn column) {
        return ((ChatEntry) column.data()).controller();
    }
}
