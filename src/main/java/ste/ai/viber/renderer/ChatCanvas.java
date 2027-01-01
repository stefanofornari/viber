package ste.ai.viber.renderer;

import java.util.ArrayList;
import java.util.List;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import atlantafx.base.controls.RingProgressIndicator;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.input.MouseEvent;
import javafx.scene.Node;
import javafx.scene.control.ContentDisplay;
import javafx.scene.transform.Scale;
import javafx.scene.control.ProgressBar;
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
    public static final double NEW_CHAT_SIZE = 100;
    public static final double COLUMN_WIDTH = 380;
    public static final double MIN_ZOOM = 0.55;
    public static final double MAX_ZOOM = 1.35;
    public static final double ZOOM_STEP = 0.1;
    private static final double MARGIN_X = 24;
    private static final double MARGIN_Y = 18;

    private final HBox track = new HBox(20);
    private final List<ChatColumn> columns = new ArrayList<>();
    private final Button newChatButton = new Button("New Chat");
    private ChatColumn active;
    private ChatColumn focused;
    private double zoom = 1;
    private final Scale zoomScale = new Scale(1, 1, 0, 0);
    private final List<Runnable> changeListeners = new ArrayList<>();
    private Runnable newChatHandler = () -> { };
    private boolean scrolling;
    private int pendingGrowth;
    private double knownContentHeight;
    private BackgroundPattern backgroundPattern = BackgroundPattern.NONE;

    /** Creates an empty canvas that only shows the "New Chat" square. */
    public ChatCanvas() {
        getStyleClass().add("chat-canvas");
        track.getStyleClass().add("chat-canvas-track");
        track.setAlignment(Pos.TOP_LEFT);
        track.setFillHeight(false);
        track.getTransforms().add(zoomScale);
        track.setPadding(new Insets(MARGIN_Y, MARGIN_X, MARGIN_Y, MARGIN_X));
        newChatButton.getStyleClass().add("new-chat-square");
        newChatButton.setId("newChatSquare");
        newChatButton.setCursor(Cursor.DEFAULT);
        newChatButton.setGraphic(FontIcon.of(Feather.PLUS, 26));
        newChatButton.setContentDisplay(ContentDisplay.TOP);
        newChatButton.setGraphicTextGap(8);
        newChatButton.setPrefSize(NEW_CHAT_SIZE, NEW_CHAT_SIZE);
        newChatButton.setMinSize(NEW_CHAT_SIZE, NEW_CHAT_SIZE);
        newChatButton.setOnAction(e -> newChatHandler.run());
        track.getChildren().add(newChatButton);
        setContent(new Group(track));
        newChatButton.setMaxSize(NEW_CHAT_SIZE, NEW_CHAT_SIZE);
        setPannable(true);
        // the cursor is set on the viewport: ScrollPane panning overwrites the cursor of the scroll pane itself
        skinProperty().addListener((o, previous, skin) -> grabCursor(lookup(".viewport")));
        // after the pointer leaves the window JavaFX does not refresh an unchanged cursor on re-entry
        addEventFilter(MouseEvent.MOUSE_ENTERED, e -> refreshCursor(e.isPrimaryButtonDown()));
        addEventFilter(MouseEvent.MOUSE_PRESSED, e -> grabCursor(Cursor.CLOSED_HAND));
        addEventFilter(MouseEvent.MOUSE_RELEASED, e -> grabCursor(Cursor.OPEN_HAND));
        // a scroll by the user decides, chat by chat, whether the chat follows its latest content
        vvalueProperty().addListener((o, was, now) -> {
            // when the content grows the scroll pane moves vvalue by itself: that is not the user scrolling
            final boolean resized = Math.abs(contentHeight() - knownContentHeight) > 0.5;
            knownContentHeight = contentHeight();
            if (!scrolling && pendingGrowth == 0 && !resized) {
                columns.forEach(ChatColumn::refreshFollow);
            }
            updateMarkers();
        });
        // the markers depend only on where the canvas is and how big it and its content are
        viewportBoundsProperty().addListener((o, was, now) -> {
            leaveRoomToCenter();
            updateMarkers();
        });
        getContent().layoutBoundsProperty().addListener((o, was, now) -> {
            updateMarkers();
            // the content may change size without moving vvalue (e.g. at the top): remember the new
            // size once the scroll pane has reacted to it, or the next scroll by the user would be
            // taken for a resize and ignored
            Platform.runLater(() -> knownContentHeight = contentHeight());
        });
    }

    private void updateMarkers() {
        columns.forEach(ChatColumn::updateMarker);
    }

    private double contentHeight() {
        return getContent().getLayoutBounds().getHeight();
    }

    private double hiddenHeight() {
        return Math.max(0, contentHeight() - getViewportBounds().getHeight());
    }

    private void grabCursor(Node viewport) {
        ifNotNull(viewport, () -> viewport.setCursor(Cursor.OPEN_HAND));
    }

    private void refreshCursor(boolean grabbing) {
        grabCursor(Cursor.DEFAULT);
        Platform.runLater(() -> Platform.runLater(
            () -> grabCursor(grabbing ? Cursor.CLOSED_HAND : Cursor.OPEN_HAND)));
    }

    private void grabCursor(Cursor cursor) {
        ifNotNull(lookup(".viewport"), () -> lookup(".viewport").setCursor(cursor));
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
        // the markers live over the viewport, outside of the scrolled content: changing them must not
        // change the bounds of the content, which makes the skin of the scroll pane reset the scroll position
        getChildren().addAll(column.above, column.below);
        activate(column);
        return column;
    }

    /**
     * Registers a listener called whenever the chats, the active chat, a
     * chat title or whether a chat is collapsed change.
     *
     * @param listener the listener, never null
     */
    public void onChange(Runnable listener) {
        requireNonNull(listener, "listener");
        changeListeners.add(listener);
    }

    private void changed() {
        leaveRoomToCenter();
        changeListeners.forEach(Runnable::run);
    }

    /** @return the pattern shown on the background of the canvas, {@link BackgroundPattern#NONE} by default */
    public BackgroundPattern backgroundPattern() {
        return backgroundPattern;
    }

    /**
     * Sets the pattern shown on the background of the canvas, behind the chats.
     *
     * @param pattern the pattern, never null; {@link BackgroundPattern#NONE} for the plain background
     */
    public void backgroundPattern(BackgroundPattern pattern) {
        requireNonNull(pattern, "pattern");
        ifNotNull(backgroundPattern.styleClass(), () -> getStyleClass().remove(backgroundPattern.styleClass()));
        backgroundPattern = pattern;
        ifNotNull(pattern.styleClass(), () -> getStyleClass().add(pattern.styleClass()));
        applyCss();
    }

    /** @return the current zoom factor, 1 meaning 100% */
    public double zoom() {
        return zoom;
    }

    /**
     * Sets the zoom factor, limited to the range {@link #MIN_ZOOM}..{@link #MAX_ZOOM}.
     *
     * @param factor the new zoom factor
     */
    public void zoom(double factor) {
        zoom = Math.round(Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, factor)) * 100) / 100.0;
        zoomScale.setX(zoom);
        zoomScale.setY(zoom);
        updateMarkers();
        changed();
    }

    /** Zooms the canvas so that all the chats fit the visible width, never enlarging. */
    public void fit() {
        // the room left after the chats is not something to fit
        final double width = track.prefWidth(-1) - (track.getPadding().getRight() - MARGIN_X);
        zoom(width <= 0 ? 1 : Math.min(1, getViewportBounds().getWidth() / width));
    }

    /**
     * Shows a chat and makes it the active one: the chat is expanded if it is
     * collapsed, focus mode ends, and the canvas scrolls so that the chat is visible.
     *
     * @param column a chat of this canvas
     */
    public void show(ChatColumn column) {
        requireNonNull(column, "column");
        if (!columns.contains(column)) {
            return;
        }
        focused = null;
        column.collapsed(false);
        activate(column);
        javafx.application.Platform.runLater(() -> reveal(column));
    }

    /**
     * Scrolls the canvas horizontally so that the given chat is visible.
     *
     * @param column a chat of this canvas
     */
    public void reveal(ChatColumn column) {
        requireNonNull(column, "column");
        final double total = track.getBoundsInLocal().getWidth() * zoom;
        final double visible = getViewportBounds().getWidth();
        if (total > visible) {
            setHvalue(Math.max(0, Math.min(1, column.view().getBoundsInParent().getMinX() * zoom / (total - visible))));
        }
    }

    /**
     * Scrolls the canvas so that the given chat is in the middle of its width,
     * starting from the top. A chat with too little on its left to reach the
     * middle stays as close to it as the canvas can scroll.
     *
     * @param column a chat of this canvas
     */
    public void center(ChatColumn column) {
        requireNonNull(column, "column");
        // the chat may have just been added: wait for it to be laid out
        Platform.runLater(() -> center(column, 3));
    }

    // the scroll bar may not know the new content size yet and then resets hvalue: retry
    private void center(ChatColumn column, int retries) {
        if (!columns.contains(column)) {
            return;
        }
        applyCss();
        layout();
        leaveRoomToCenter();
        // the scroll pane takes the new content size only when it is laid out again
        requestLayout();
        layout();
        setVvalue(0);
        final double visible = getViewportBounds().getWidth();
        final double hidden = getContent().getLayoutBounds().getWidth() - visible;
        // not the bounds in the parent, which include the shadow of the active chat
        final double middle = column.view.getLayoutX() + column.view.getWidth() / 2;
        final double left = middle * zoom - visible / 2;
        final double target = hidden > 0 ? Math.max(0, Math.min(1, left / hidden)) : 0;
        setHvalue(target);
        if (retries > 0 && Math.abs(getHvalue() - target) > 0.001) {
            Platform.runLater(() -> center(column, retries - 1));
        }
    }

    // the last chat is near the end of the canvas: without some room after the
    // "New Chat" square the canvas could not scroll it to the middle
    private void leaveRoomToCenter() {
        double right = MARGIN_X;
        if (!columns.isEmpty()) {
            final double after = columns.getLast().view().prefWidth(-1) / 2 + track.getSpacing() + NEW_CHAT_SIZE;
            right = Math.max(MARGIN_X, getViewportBounds().getWidth() / zoom / 2 - after);
        }
        if (Math.abs(track.getPadding().getRight() - right) > 0.5) {
            track.setPadding(new Insets(MARGIN_Y, right, MARGIN_Y, MARGIN_X));
        }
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
        getChildren().removeAll(column.above, column.below);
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
        changed();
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
        changed();
    }

    private void focusOn(ChatColumn column) {
        focused = focused == column ? null : column;
        if (focused != null) {
            activate(column);
        }
        columns.forEach(ChatColumn::refresh);
        changed();
    }

    /** One chat on the canvas: a column, or a square when collapsed. */
    public class ChatColumn {

        private String title;
        private final StackPane view = new StackPane();
        private final VBox column = new VBox();
        private final Button square = new Button();
        private final Label titleLabel = new Label();
        private final ProgressBar memoryBar = new ProgressBar(0);
        private final Tooltip memoryTip = new Tooltip();
        private final VBox actions = new VBox();
        private final RingProgressIndicator ring = new RingProgressIndicator(0, false);
        private Runnable forgetHandler = () -> { };
        private Object data;
        private boolean collapsed;
        private boolean followLatest = true;
        private MessageOrder messageOrder = MessageOrder.NEWEST_AT_BOTTOM;
        private Region watched;
        private final javafx.beans.value.ChangeListener<Number> contentHeightListener = (o, was, now) -> {
            pendingGrowth++;
            Platform.runLater(() -> {
                pendingGrowth--;
                contentChanged();
            });
        };
        // one marker for each end of the chat that is out of view: the newest end and the oldest end
        private final Button above = new Button(null, FontIcon.of(Feather.ARROW_UP, 18));
        private final Button below = new Button(null, FontIcon.of(Feather.ARROW_DOWN, 18));

        private ChatColumn(String title, Node content) {
            this.title = title;
            column.getStyleClass().add("chat-column");
            column.setPrefWidth(COLUMN_WIDTH);
            column.setMinWidth(COLUMN_WIDTH);
            column.setMaxWidth(COLUMN_WIDTH);
            column.setOnMousePressed(e -> activate(this));

            memoryBar.setId("contextBar");
            memoryBar.getStyleClass().add("memory-bar");
            memoryBar.setPrefHeight(6);
            memoryBar.setMinHeight(6);
            memoryBar.setMaxHeight(6);
            memoryBar.setMaxWidth(Double.MAX_VALUE);
            memoryBar.setTooltip(memoryTip);
            // hidden but managed: showing it never shifts the chat
            memoryBar.setVisible(false);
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

            final Button focus = actionButton("focus", "Focus on this chat", Feather.MAXIMIZE, () -> focusOn(this));
            final Button collapse = actionButton("collapse", "Collapse", Feather.MINUS, () -> collapsed(true));
            final Button wrapUp = actionButton("wrapUp", "Wrap-up in a new chat (TODO)", Feather.ARROW_RIGHT, () -> { });
            final Button summarize = actionButton("summarize", "Summarize (TODO)", Feather.ALIGN_LEFT, () -> { });
            final Button forget = actionButton("forget", "Forget (delete this chat)", Feather.TRASH_2, () -> forgetHandler.run());
            forget.getStyleClass().add("danger");
            actions.getChildren().addAll(focus, collapse, wrapUp, summarize, forget);
            actions.getStyleClass().add("chat-actions");
            actions.setSpacing(4);
            actions.setAlignment(Pos.TOP_CENTER);
            actions.setFillWidth(false);

            VBox.setVgrow(content, Priority.ALWAYS);
            column.getChildren().addAll(header, content);
            VBox.setMargin(actions, Insets.EMPTY);
            final VBox tab = new VBox(actions);
            tab.setPadding(new Insets(12, 0, 0, 0));
            final HBox withActions = new HBox(column, tab);
            withActions.setAlignment(Pos.TOP_LEFT);
            withActions.setFillHeight(false);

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
            // the canvas shows a grab cursor: a chat is not part of the surface that can be grabbed
            view.setCursor(Cursor.DEFAULT);
            above.setId("moreAbove");
            below.setId("moreBelow");
            for (Button marker : new Button[] {above, below}) {
                marker.getStyleClass().add("chat-more-below");
                marker.setFocusTraversable(false);
                marker.setVisible(false);
                marker.setManaged(false);
            }
            above.setOnAction(e -> { if (newestOnTop()) showLatest(); else showOldest(); });
            below.setOnAction(e -> { if (newestOnTop()) showOldest(); else showLatest(); });
            describeMarkers();
            view.getChildren().addAll(withActions, square);
            watch(content);
            refresh();
        }

        // only the height of the content tells new content: borders and styles of the column change its height too
        private void watch(Node content) {
            if (watched != null) {
                watched.heightProperty().removeListener(contentHeightListener);
            }
            watched = content instanceof Region region ? region : null;
            if (watched != null) {
                watched.heightProperty().addListener(contentHeightListener);
            }
        }

        /** @return true while the down marker is shown, i.e. while the bottom of this chat is below the view */
        public boolean moreBelow() {
            return below.isVisible();
        }

        /** @return true while the up marker is shown, i.e. while the top of this chat is above the view */
        public boolean moreAbove() {
            return above.isVisible();
        }

        private void describeMarkers() {
            final String newest = "Scroll to the newest messages of the chat";
            final String oldest = "Scroll to the oldest messages of the chat";
            above.setAccessibleText(newestOnTop() ? newest : oldest);
            below.setAccessibleText(newestOnTop() ? oldest : newest);
        }

        /** @return where the newest messages of this chat are shown */
        public MessageOrder messageOrder() {
            return messageOrder;
        }

        /**
         * Sets where the newest messages of this chat are shown, so that following and the
         * marker track that end. A chat that was following its new content keeps following
         * it at the new end.
         *
         * @param messageOrder the order of the messages of the chat
         */
        public void messageOrder(MessageOrder messageOrder) {
            requireNonNull(messageOrder, "messageOrder");
            if (this.messageOrder == messageOrder) {
                return;
            }
            this.messageOrder = messageOrder;
            describeMarkers();
            if (followLatest && active() && !collapsed()) {
                showLatest();
            } else {
                Platform.runLater(this::updateMarker);
            }
        }

        /** Scrolls the canvas so that the newest end of this chat is in view, with some margin. */
        public void showLatest() {
            followLatest = true;
            Platform.runLater(() -> {
                scrollToNewest(true);
                knownContentHeight = contentHeight();
                columns.forEach(ChatColumn::refreshFollow);
                updateMarkers();
            });
        }

        /** Scrolls the canvas so that the oldest end of this chat is in view, with some margin, and stops following. */
        public void showOldest() {
            followLatest = false;
            Platform.runLater(() -> {
                scrollToEnd(!newestOnTop(), true, 3);
                knownContentHeight = contentHeight();
                columns.forEach(ChatColumn::refreshFollow);
                updateMarkers();
            });
        }

        // new content is followed if the chat is active and its bottom was in view
        private void contentChanged() {
            if (!columns.contains(this) || collapsed()) {
                return;
            }
            ChatCanvas.this.layout();
            if (followLatest && active()) {
                scrollToNewest(false);
            }
            knownContentHeight = contentHeight();
            columns.forEach(ChatColumn::refreshFollow);
            updateMarkers();
        }

        private double bottom() {
            return (view.getLayoutY() + view.getHeight()) * zoom;
        }

        private boolean bottomVisible() {
            final double top = getVvalue() * hiddenHeight();
            return bottom() >= top && bottom() <= top + getViewportBounds().getHeight() + 1;
        }

        private double top() {
            return view.getLayoutY() * zoom;
        }

        private boolean topVisible() {
            final double viewTop = getVvalue() * hiddenHeight();
            return top() >= viewTop - 1 && top() <= viewTop + getViewportBounds().getHeight();
        }

        private boolean newestOnTop() {
            return messageOrder == MessageOrder.NEWEST_ON_TOP;
        }

        private boolean newestVisible() {
            return newestOnTop() ? topVisible() : bottomVisible();
        }

        private void refreshFollow() {
            if (!collapsed()) {
                followLatest = newestVisible();
            }
        }

        // forced: the user asked to go to the newest end, so it is aligned even if it is already (partly) in view
        private void scrollToNewest(boolean forced) {
            scrollToNewest(forced, 3);
        }

        private void scrollToNewest(boolean forced, int retries) {
            if (forced || !newestVisible()) {
                scrollToEnd(newestOnTop(), forced, retries);
            }
        }

        // the scroll bar of the scroll pane may not know the new content size yet and then resets vvalue: retry
        private void scrollToEnd(boolean toTop, boolean forced, int retries) {
            scrolling = true;
            try {
                ChatCanvas.this.layout();
                final double hidden = hiddenHeight();
                if (hidden > 0) {
                    final double viewTop = toTop
                        ? top() - 12 * zoom
                        : bottom() + 12 * zoom - getViewportBounds().getHeight();
                    final double target = Math.max(0, Math.min(hidden, viewTop)) / hidden;
                    setVvalue(target);
                    if (retries > 0 && Math.abs(getVvalue() - target) > 0.01) {
                        Platform.runLater(() -> scrollToEnd(toTop, forced, retries - 1));
                    }
                }
            } finally {
                scrolling = false;
            }
        }

        private boolean bottomBelowView() {
            return bottom() > getVvalue() * hiddenHeight() + getViewportBounds().getHeight() + 1;
        }

        private boolean topAboveView() {
            return top() < getVvalue() * hiddenHeight() - 1;
        }

        // a marker shows for each end of the chat that is out of the view, over the top (or the bottom)
        // of the viewport, centered on the chat
        private void updateMarker() {
            boolean show = columns.contains(this) && !collapsed() && view.getScene() != null;
            double centerX = 0;
            if (show) {
                centerX = sceneToLocal(view.localToScene(COLUMN_WIDTH / 2, 0)).getX();
                show = centerX >= 0 && centerX <= getViewportBounds().getWidth();
            }
            // the minY of the viewport bounds follows the scroll position: only its height tells where the bottom is
            place(above, show && topAboveView(), centerX, getInsets().getTop() + 12);
            place(below, show && bottomBelowView(), centerX, -1);
        }

        // y negative: just above the bottom of the viewport
        private void place(Button marker, boolean show, double centerX, double y) {
            marker.setVisible(show);
            if (!show) {
                return;
            }
            marker.applyCss();
            marker.autosize();
            if (y < 0) {
                y = getInsets().getTop() + getViewportBounds().getHeight() - marker.getHeight() - 12;
            }
            marker.relocate(centerX - marker.getWidth() / 2, y);
        }

        private Button actionButton(String id, String tooltip, Feather icon, Runnable action) {
            final Button button = new Button(null, FontIcon.of(icon, 15));
            final Tooltip tip = new Tooltip(tooltip);
            tip.setShowDelay(javafx.util.Duration.millis(250));
            button.setTooltip(tip);
            button.setId(id);
            button.setFocusTraversable(false);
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

        /** @return the used fraction of the context shown by the bar, negative when hidden */
        public double context() {
            return memoryBar.isVisible() ? memoryBar.getProgress() : -1;
        }

        /**
         * Shows how much of its context window this chat uses, as a thin bar on top of the chat.
         *
         * @param fraction the used fraction in [0, 1]; a negative value hides the bar
         * @param tooltip the text shown when hovering the bar
         */
        public void context(double fraction, String tooltip) {
            final boolean known = fraction >= 0;
            memoryBar.setVisible(known);
            memoryBar.setProgress(known ? Math.min(1, fraction) : 0);
            memoryTip.setText(tooltip);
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
            changed();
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
            watch(content);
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
            final boolean changed = this.collapsed != collapsed;
            this.collapsed = collapsed;
            if (collapsed && active == this) {
                columns.stream().filter(c -> c != this && !c.collapsed()).findFirst()
                    .ifPresent(ChatCanvas.this::activate);
            }
            refresh();
            if (changed) {
                ChatCanvas.this.changed();
            }
        }

        /**
         * Tells whether the user collapsed this chat; unlike {@link #collapsed()}
         * a chat only hidden by focus mode is not collapsed by the user.
         *
         * @return true if the user collapsed the chat
         */
        public boolean collapsedByUser() {
            return collapsed;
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
            final javafx.css.PseudoClass activeState = javafx.css.PseudoClass.getPseudoClass("active");
            column.pseudoClassStateChanged(activeState, active());
            actions.pseudoClassStateChanged(activeState, active());
            updateMarker();
        }
    }
}
