package ste.ai.viber.renderer;

import java.util.ArrayList;
import java.util.List;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import atlantafx.base.controls.RingProgressIndicator;
import javafx.scene.Node;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.Tooltip;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import ste.lazyjava.safe.Safe;

/**
 * A canvas that shows the chats of a conversation side by side, one column per
 * chat. The canvas scrolls in both directions; a column takes the height its
 * content needs. A chat can be collapsed to a small square, and the other
 * chats can be collapsed to focus on one. The last element of the canvas is
 * the "New Chat" square.
 */
public class ChatCanvas extends ScrollPane implements Safe {

    public static final double SQUARE_SIZE = 200;
    public static final double COLUMN_WIDTH = 380;

    private final HBox track = new HBox(20);
    private final List<ChatColumn> columns = new ArrayList<>();
    private final Button newChatButton = new Button("New Chat");
    private ChatColumn active;
    private ChatColumn focused;
    private Runnable newChatHandler = () -> { };

    /** Creates an empty canvas that only shows the "New Chat" square. */
    public ChatCanvas() {
        getStyleClass().add("chat-canvas");
        track.getStyleClass().add("chat-canvas-track");
        track.setAlignment(Pos.TOP_LEFT);
        track.setPadding(new Insets(18, 24, 18, 24));
        newChatButton.getStyleClass().add("new-chat-square");
        newChatButton.setId("newChatSquare");
        newChatButton.setPrefSize(SQUARE_SIZE, SQUARE_SIZE);
        newChatButton.setMinSize(SQUARE_SIZE, SQUARE_SIZE);
        newChatButton.setOnAction(e -> newChatHandler.run());
        track.getChildren().add(newChatButton);
        setContent(track);
        newChatButton.setMaxSize(SQUARE_SIZE, SQUARE_SIZE);
        setFitToHeight(true);
        setPannable(true);
    }

    /**
     * Sets what happens when the user presses the "New Chat" square.
     *
     * @param handler the action to run, never null
     */
    public void newChatHandler(Runnable handler) {
        requireNonNull(handler, "handler");
        this.newChatHandler = handler;
    }

    /**
     * Appends a chat column before the "New Chat" square and makes it active.
     *
     * @param title the chat title
     * @param content the chat content
     * @return the new column
     */
    public ChatColumn addChat(String title, Node content) {
        requireNonBlank(title, "title");
        requireNonNull(content, "content");
        final ChatColumn column = new ChatColumn(title, content);
        columns.add(column);
        track.getChildren().add(columns.size() - 1, column.view());
        activate(column);
        return column;
    }

    /** Removes all chats from the canvas. */
    public void clear() {
        new ArrayList<>(columns).forEach(this::remove);
    }

    /** @return the chats on the canvas, in order */
    public List<ChatColumn> chats() {
        return List.copyOf(columns);
    }

    /** @return the active chat, or null if there is none */
    public ChatColumn activeChat() {
        return active;
    }

    /** @return true while only one chat is shown and the others are squares */
    public boolean focusMode() {
        return focused != null;
    }

    /**
     * Removes a chat from the canvas. If it was active, a neighbour becomes active.
     *
     * @param column the chat to remove
     */
    public void remove(ChatColumn column) {
        final int index = columns.indexOf(column);
        if (index < 0) {
            return;
        }
        columns.remove(index);
        track.getChildren().remove(column.view());
        if (focused == column) {
            focused = null;
            columns.forEach(ChatColumn::refresh);
        }
        if (active == column) {
            active = null;
            if (!columns.isEmpty()) {
                activate(columns.get(Math.min(index, columns.size() - 1)));
            }
        }
        columns.forEach(ChatColumn::refresh);
    }

    /**
     * Makes a chat the active one, the one that receives the prompts.
     *
     * @param column a chat of this canvas
     */
    public void select(ChatColumn column) {
        requireNonNull(column, "column");
        if (columns.contains(column)) {
            activate(column);
        }
    }

    private void activate(ChatColumn column) {
        active = column;
        columns.forEach(ChatColumn::refresh);
    }

    private void focusOn(ChatColumn column) {
        focused = focused == column ? null : column;
        if (focused != null) {
            activate(column);
        }
        columns.forEach(ChatColumn::refresh);
    }

    /** One chat on the canvas: a column, or a square when collapsed. */
    public class ChatColumn {

        private String title;
        private final StackPane view = new StackPane();
        private final VBox column = new VBox();
        private final Button square = new Button();
        private final Label titleLabel = new Label();
        private final Region memoryBar = new Region();
        private final RingProgressIndicator ring = new RingProgressIndicator(0, false);
        private Runnable forgetHandler = () -> { };
        private Object data;
        private boolean collapsed;

        private ChatColumn(String title, Node content) {
            this.title = title;
            column.getStyleClass().add("chat-column");
            column.setPrefWidth(COLUMN_WIDTH);
            column.setMinWidth(COLUMN_WIDTH);
            column.setMaxWidth(COLUMN_WIDTH);
            column.setOnMousePressed(e -> activate(this));

            memoryBar.getStyleClass().add("memory-bar");
            memoryBar.setPrefHeight(6);
            memoryBar.setMaxHeight(6);
            titleLabel.getStyleClass().add("chat-column-title");
            HBox.setHgrow(titleLabel, Priority.ALWAYS);
            ring.setMinSize(16, 16);
            ring.setPrefSize(16, 16);
            ring.setMaxSize(16, 16);
            ring.setProgress(ProgressIndicator.INDETERMINATE_PROGRESS);
            ring.setVisible(false);
            ring.setManaged(false);
            final VBox header = new VBox(memoryBar, new HBox(8, ring, titleLabel));
            header.getStyleClass().add("chat-column-header");

            final Button collapse = actionButton("collapse", "Collapse", Feather.MINUS, () -> collapsed(true));
            final Button focus = actionButton("focus", "Focus", Feather.MAXIMIZE, () -> focusOn(this));
            final Button forget = actionButton("forget", "Forget", Feather.TRASH_2, () -> forgetHandler.run());
            final VBox actions = new VBox(4, focus, collapse, forget);
            actions.getStyleClass().add("chat-actions");
            actions.setAlignment(Pos.TOP_CENTER);

            VBox.setVgrow(content, Priority.ALWAYS);
            column.getChildren().addAll(header, content);
            final HBox withActions = new HBox(column, actions);
            withActions.setAlignment(Pos.TOP_LEFT);

            square.getStyleClass().add("chat-square");
            square.setPrefSize(SQUARE_SIZE, SQUARE_SIZE);
            square.setMinSize(SQUARE_SIZE, SQUARE_SIZE);
            square.setMaxSize(SQUARE_SIZE, SQUARE_SIZE);
            square.setOnAction(e -> {
                collapsed(false);
                if (focused != null && focused != this) {
                    focused = null;
                }
                activate(this);
            });

            view.setAlignment(Pos.TOP_LEFT);
            view.getChildren().addAll(withActions, square);
            refresh();
        }

        private Button actionButton(String id, String tooltip, Feather icon, Runnable action) {
            final Button button = new Button(null, FontIcon.of(icon));
            button.setTooltip(new Tooltip(tooltip));
            button.setId(id);
            button.getStyleClass().addAll("flat", "chat-action");
            button.setAccessibleText(tooltip);
            button.setOnAction(e -> action.run());
            return button;
        }

        /**
         * Sets what happens when the user presses the forget button of this chat.
         *
         * @param handler the action to run, never null
         */
        public void onForget(Runnable handler) {
            requireNonNull(handler, "handler");
            this.forgetHandler = handler;
        }

        /** @return the object attached to this chat by its owner, or null */
        public Object data() {
            return data;
        }

        /** @param data the object to attach to this chat */
        public void data(Object data) {
            this.data = data;
        }

        /** @return true while the activity ring of this chat is shown */
        public boolean busy() {
            return ring.isVisible();
        }

        /**
         * Shows or hides the activity ring in the header of this chat.
         *
         * @param busy true while the chat communicates
         */
        public void busy(boolean busy) {
            ring.setVisible(busy);
            ring.setManaged(busy);
        }

        /**
         * Changes the chat title.
         *
         * @param title the new title
         */
        public void title(String title) {
            requireNonBlank(title, "title");
            this.title = title;
            refresh();
        }

        /** @return the content node of this chat */
        public Node content() {
            return column.getChildren().get(1);
        }

        /**
         * Replaces the content of this chat.
         *
         * @param content the new content
         */
        public void content(Node content) {
            requireNonNull(content, "content");
            VBox.setVgrow(content, Priority.ALWAYS);
            column.getChildren().set(1, content);
        }

        Node view() {
            return view;
        }

        /** @return the chat title */
        public String title() {
            return title;
        }

        /** @return the 1-based position of the chat on the canvas */
        public int number() {
            return columns.indexOf(this) + 1;
        }

        /** @return true if the chat is shown as a square, by choice or because of focus mode */
        public boolean collapsed() {
            return collapsed || (focused != null && focused != this);
        }

        /**
         * Collapses the chat to a square, or expands it.
         *
         * @param collapsed true to collapse
         */
        public void collapsed(boolean collapsed) {
            this.collapsed = collapsed;
            if (collapsed && active == this) {
                columns.stream().filter(c -> c != this && !c.collapsed()).findFirst()
                    .ifPresent(ChatCanvas.this::activate);
            }
            refresh();
        }

        /** @return true if this is the chat that receives the prompts */
        public boolean active() {
            return active == this;
        }

        /**
         * Sets how much of the chat's memory is used.
         *
         * @param fraction a value between 0 and 1
         */
        public void memoryUsage(double fraction) {
            final double f = Math.max(0, Math.min(1, fraction));
            memoryBar.setMaxWidth(COLUMN_WIDTH * f);
            memoryBar.setPrefWidth(COLUMN_WIDTH * f);
        }

        private void refresh() {
            final boolean closed = collapsed();
            final String label = "#" + number() + " " + title;
            titleLabel.setText(label);
            square.setText(label + "\n\nClick to expand");
            column.setVisible(!closed);
            column.setManaged(!closed);
            column.getParent().setVisible(!closed);
            column.getParent().setManaged(!closed);
            square.setVisible(closed);
            square.setManaged(closed);
            column.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("active"), active());
        }
    }
}
