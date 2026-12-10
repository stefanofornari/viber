package ste.ai.viber.renderer;

import java.util.ArrayList;
import java.util.List;
import javafx.geometry.Pos;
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
        reset.getStyleClass().add("flat");
        reset.setTooltip(new Tooltip("Reset zoom"));
        reset.setOnAction(e -> canvas.zoom(1));
        final Button fit = new Button("Fit view");
        fit.setId("zoomFit");
        fit.getStyleClass().add("flat");
        fit.setOnAction(e -> canvas.fit());
        getChildren().addAll(breadcrumbs, spacer,
            zoomButton("zoomOut", "\u2212", "Zoom out", -ChatCanvas.ZOOM_STEP), reset,
            zoomButton("zoomIn", "+", "Zoom in", ChatCanvas.ZOOM_STEP), fit);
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
        button.getStyleClass().add("flat");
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
        breadcrumbs.getChildren().setAll(nodes);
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
        button.getStyleClass().addAll("crumb", "flat");
        button.setOnAction(e -> {
            canvas.select(target);
            canvas.reveal(target);
        });
        return button;
    }

    /**
     * A single line of crumbs: each crumb is shown whole or not at all, from
     * the first one while there is room for it. It never asks for more width
     * than the room it is given.
     */
    private static final class CrumbRow extends Region {

        private static final double GAP = 4;

        @Override
        protected void layoutChildren() {
            double x = 0;
            boolean full = false;
            for (Node node : getChildren()) {
                final double w = node.prefWidth(-1);
                if (!full && (x == 0 || x + w <= getWidth())) {
                    node.setVisible(true);
                    node.resizeRelocate(x, 0, w, getHeight());
                    x += w + GAP;
                } else {
                    full = true;
                    node.setVisible(false);
                }
            }
        }

        @Override
        protected double computeMinWidth(double height) {
            return 0;
        }

        @Override
        protected double computePrefWidth(double height) {
            return getChildren().stream().mapToDouble(n -> n.prefWidth(-1) + GAP).sum();
        }

        @Override
        protected double computePrefHeight(double width) {
            return getChildren().stream().mapToDouble(n -> n.prefHeight(-1)).max().orElse(0);
        }
    }
}
