package ste.ai.viber.renderer;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import ste.lazyjava.safe.Safe;

/**
 * The thin bar on top of a {@link ChatCanvas}: breadcrumbs on the left, which
 * show where the active chat is and let the user jump to it, and the zoom
 * controls on the right.
 */
public class CanvasBar extends HBox implements Safe {

    private final ChatCanvas canvas;
    private final HBox breadcrumbs = new HBox(2);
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
        breadcrumbs.setAlignment(Pos.CENTER_LEFT);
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
            zoomButton("zoomOut", "−", "Zoom out", -ChatCanvas.ZOOM_STEP), reset,
            zoomButton("zoomIn", "+", "Zoom in", ChatCanvas.ZOOM_STEP), fit);
        canvas.onChange(this::refresh);
        refresh();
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
        breadcrumbs.getChildren().clear();
        breadcrumbs.getChildren().add(crumb("Conversation", null, false));
        final ChatCanvas.ChatColumn active = canvas.activeChat();
        if (active != null) {
            breadcrumbs.getChildren().addAll(new Label("›"), crumb("#" + active.number() + " " + active.title(), active, true));
        }
    }

    private Button crumb(String text, ChatCanvas.ChatColumn target, boolean current) {
        final Button button = new Button(text);
        button.getStyleClass().addAll("crumb", "flat");
        if (current) {
            button.getStyleClass().add("current");
        }
        button.setOnAction(e -> {
            final ChatCanvas.ChatColumn column = target != null ? target
                : canvas.chats().isEmpty() ? null : canvas.chats().get(0);
            if (column != null) {
                canvas.select(column);
                canvas.reveal(column);
            }
        });
        return button;
    }
}
