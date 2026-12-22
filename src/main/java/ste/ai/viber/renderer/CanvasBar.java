package ste.ai.viber.renderer;

import java.util.ArrayList;
import java.util.List;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Labeled;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import ste.lazyjava.safe.Safe;

/**
 * The thin bar on top of a {@link ChatCanvas}: breadcrumbs on the left, which
 * show the conversation and its chats and let the user jump to a chat, and
 * the zoom controls on the right.
 *
 * <p>The breadcrumbs are a {@code Conversation} label followed by one crumb
 * per chat, labelled {@code #n title}, in canvas order. The crumb of the
 * active chat is bold and is not a button, so it cannot be clicked. The row
 * shows as many whole crumbs as fit its width, in one line.</p>
 */
public class CanvasBar extends HBox implements Safe {

    static final double CRUMB_MAX_WIDTH = 190;
    private static final String SEPARATOR = "\u203a";

    private final ChatCanvas canvas;
    private final CrumbRow breadcrumbs = new CrumbRow();
    private final List<Labeled> crumbs = new ArrayList<>();
    private final Label zoomLabel = new Label();
    private ChatCanvas.ChatColumn lastActive;

    /**
     * Creates the bar for the given canvas and keeps it up to date.
     *
     * @param canvas the canvas shown below the bar, never null
     */
    public CanvasBar(ChatCanvas canvas) {
        requireNonNull(canvas, "canvas");
        this.canvas = canvas;
        getStyleClass().add("canvas-bar");
        setAlignment(Pos.CENTER_LEFT);
        setSpacing(10);
        breadcrumbs.setId("breadcrumbs");
        HBox.setHgrow(breadcrumbs, Priority.ALWAYS);
        final Region spacer = new Region();
        zoomLabel.setId("zoomLabel");
        zoomLabel.getStyleClass().add("zoom-label");
        final Button reset = new Button(null, zoomLabel);
        reset.setId("zoomReset");
        reset.getStyleClass().addAll("flat", "canvas-bar-button");
        reset.setTooltip(new Tooltip("Reset zoom"));
        reset.setOnAction(e -> canvas.zoom(1));
        final Button fit = new Button("Fit view");
        fit.setId("zoomFit");
        fit.getStyleClass().addAll("flat", "canvas-bar-button");
        fit.setOnAction(e -> canvas.fit());
        // the zoom controls are one group, as in the mockup: a framed strip with tight, even spacing
        final HBox zoom = new HBox(2,
            zoomButton("zoomOut", "\u2212", "Zoom out", -ChatCanvas.ZOOM_STEP), reset,
            zoomButton("zoomIn", "+", "Zoom in", ChatCanvas.ZOOM_STEP), fit);
        zoom.getStyleClass().add("zoom-controls");
        zoom.setAlignment(Pos.CENTER);
        getChildren().addAll(breadcrumbs, spacer, zoom);
        canvas.onChange(this::refresh);
        refresh();
    }

    /** @return the text of all the crumbs, visible or not, in order */
    List<String> crumbs() {
        return crumbs.stream().map(Labeled::getText).toList();
    }

    /** @return the text of the crumbs that are currently shown, in order */
    List<String> visibleCrumbs() {
        return crumbs.stream().filter(c -> c.getParent().isVisible()).map(Labeled::getText).toList();
    }

    /**
     * @param text the text of a crumb
     * @return the crumb with the given text, or null
     */
    Labeled crumb(String text) {
        return crumbs.stream().filter(c -> c.getText().equals(text)).findFirst().orElse(null);
    }

    private Button zoomButton(String id, String text, String tooltip, double delta) {
        final Button button = new Button(text);
        button.setId(id);
        button.getStyleClass().addAll("flat", "canvas-bar-button");
        button.setTooltip(new Tooltip(tooltip));
        button.setAccessibleText(tooltip);
        button.setOnAction(e -> canvas.zoom(canvas.zoom() + delta));
        return button;
    }

    private void refresh() {
        zoomLabel.setText(Math.round(canvas.zoom() * 100) + "%");
        crumbs.clear();
        final List<Node> nodes = new ArrayList<>();
        final Label conversation = label("Conversation", false);
        crumbs.add(conversation);
        nodes.add(wrap(conversation, false));
        for (ChatCanvas.ChatColumn column : canvas.chats()) {
            final String text = "#" + column.number() + " " + column.title();
            final Labeled crumb = column.active() ? label(text, true) : button(text, column);
            crumb.setTooltip(new Tooltip(text));
            crumbs.add(crumb);
            nodes.add(wrap(crumb, true));
        }
        breadcrumbs.crumbs(nodes);
        final ChatCanvas.ChatColumn active = canvas.activeChat();
        if (active != lastActive) {
            lastActive = active;
            if (active != null) {
                breadcrumbs.reveal(canvas.chats().indexOf(active) + 1);
            }
        }
    }

    private Node wrap(Labeled crumb, boolean separator) {
        crumb.setMaxWidth(CRUMB_MAX_WIDTH);
        final HBox box = new HBox(2);
        box.setAlignment(Pos.CENTER_LEFT);
        if (separator) {
            box.getChildren().add(new Label(SEPARATOR));
        }
        box.getChildren().add(crumb);
        return box;
    }

    private Label label(String text, boolean current) {
        final Label label = new Label(text);
        label.getStyleClass().add("crumb");
        if (current) {
            label.getStyleClass().add("current");
        }
        return label;
    }

    private Button button(String text, ChatCanvas.ChatColumn target) {
        final Button button = new Button(text);
        button.getStyleClass().addAll("crumb", "flat", "canvas-bar-button");
        button.setOnAction(e -> canvas.show(target));
        return button;
    }

    /**
     * A single line of crumbs: each crumb is shown whole or not at all. When
     * not all of them fit, the row starts from a chosen crumb and shows the
     * `<` and `>` buttons, which move that first crumb by one. The `<` button
     * is placed before the first visible crumb and the `>` button right after
     * the last visible one. The row never asks for more width than it is given.
     */
    private static final class CrumbRow extends Region {

        private static final double GAP = 4;
        private static final double BUTTON_SIZE = 28;

        private final Button previous = scrollButton("crumbPrevious", Feather.CHEVRON_LEFT, "Previous crumbs", -1);
        private final Button next = scrollButton("crumbNext", Feather.CHEVRON_RIGHT, "Next crumbs", 1);
        private List<Node> nodes = List.of();
        private int start;
        private int revealIndex = -1;

        CrumbRow() {
            getChildren().addAll(previous, next);
        }

        void crumbs(List<Node> crumbs) {
            nodes = List.copyOf(crumbs);
            final List<Node> all = new ArrayList<>(nodes);
            all.add(previous);
            all.add(next);
            getChildren().setAll(all);
            requestLayout();
        }

        /** Scrolls, at the next layout, just enough to show the given crumb. */
        void reveal(int index) {
            revealIndex = index;
            requestLayout();
        }

        private Button scrollButton(String id, Feather icon, String tooltip, int step) {
            // an icon and no padding: the default button padding leaves no room for text in 28 px
            final Button button = new Button(null, FontIcon.of(icon, 14));
            button.setPadding(Insets.EMPTY);
            button.setId(id);
            button.getStyleClass().addAll("flat", "canvas-bar-button");
            button.setTooltip(new Tooltip(tooltip));
            button.setAccessibleText(tooltip);
            button.setFocusTraversable(false);
            button.setMinSize(BUTTON_SIZE, BUTTON_SIZE);
            button.setPrefSize(BUTTON_SIZE, BUTTON_SIZE);
            button.setMaxSize(BUTTON_SIZE, BUTTON_SIZE);
            button.setOnAction(e -> {
                start = Math.max(0, Math.min(nodes.size() - 1, start + step));
                requestLayout();
            });
            return button;
        }

        private double widthOf(int index) {
            return nodes.get(index).prefWidth(-1) + GAP;
        }

        private double rangeWidth(int from, int to) {
            double width = 0;
            for (int i = from; i < to; i++) {
                width += widthOf(i);
            }
            return width;
        }

        private int endFor(int from, double available) {
            double used = 0;
            int end = from;
            while (end < nodes.size()) {
                final double w = widthOf(end);
                if (end > from && used + w > available) {
                    break;
                }
                used += w;
                end++;
            }
            return end;
        }

        @Override
        protected void layoutChildren() {
            if (getWidth() <= 0) {
                return; // not sized yet: keep the pending reveal for the first real layout
            }
            final double height = getHeight();
            final int count = nodes.size();
            final double total = nodes.isEmpty() ? 0 : java.util.stream.IntStream.range(0, count).mapToDouble(this::widthOf).sum();
            final boolean overflow = total > getWidth();
            final double available = getWidth() - 2 * (BUTTON_SIZE + GAP);
            int end = count;
            double x = 0;
            if (!overflow) {
                start = 0;
            } else {
                start = Math.max(0, Math.min(start, count - 1));
                if (revealIndex >= 0) {
                    if (revealIndex < start) {
                        start = revealIndex;
                    } else {
                        while (start < revealIndex && endFor(start, available) <= revealIndex) {
                            start++;
                        }
                    }
                }
                end = endFor(start, available);
                // at the end of the row, use the room left on the right for earlier crumbs
                while (end >= count && start > 0 && rangeWidth(start - 1, count) <= available) {
                    start--;
                }
                x = BUTTON_SIZE + GAP;
            }
            revealIndex = -1;
            previous.setVisible(overflow);
            next.setVisible(overflow);
            if (overflow) {
                previous.setDisable(start == 0);
                next.setDisable(end >= count);
                previous.resizeRelocate(0, (height - BUTTON_SIZE) / 2, BUTTON_SIZE, BUTTON_SIZE);
            }
            for (int i = 0; i < count; i++) {
                final Node node = nodes.get(i);
                final boolean shown = i >= start && i < end;
                node.setVisible(shown);
                if (shown) {
                    final double w = widthOf(i) - GAP;
                    node.resizeRelocate(x, 0, w, height);
                    x += w + GAP;
                }
            }
            if (overflow) {
                next.resizeRelocate(x, (height - BUTTON_SIZE) / 2, BUTTON_SIZE, BUTTON_SIZE);
            }
        }

        @Override
        protected double computeMinWidth(double height) {
            return 0;
        }

        @Override
        protected double computePrefWidth(double height) {
            return nodes.stream().mapToDouble(n -> n.prefWidth(-1) + GAP).sum();
        }

        @Override
        protected double computePrefHeight(double width) {
            return Math.max(BUTTON_SIZE, nodes.stream().mapToDouble(n -> n.prefHeight(-1)).max().orElse(0));
        }
    }
}
