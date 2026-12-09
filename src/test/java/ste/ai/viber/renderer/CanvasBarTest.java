package ste.ai.viber.renderer;

import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.BDDAssertions.then;

@org.junit.jupiter.api.extension.ExtendWith(ste.ai.viber.cli.TestNameLogger.class)
class CanvasBarTest extends org.testfx.framework.junit5.ApplicationTest {

    private ChatCanvas canvas;

    @Override
    public void start(Stage stage) {
        canvas = new ChatCanvas();
        final VBox box = new VBox(new CanvasBar(canvas), canvas);
        stage.setScene(ste.ai.viber.test.FXTestSupport.styled(new Scene(box, 900, 500)));
        stage.show();
    }

    @Test
    void breadcrumbs_show_the_conversation_and_the_active_chat() {
        interact(() -> {
            canvas.addChat("first", new Pane());
            canvas.addChat("second", new Pane());
        });

        final javafx.scene.layout.HBox crumbs = (javafx.scene.layout.HBox) lookup("#breadcrumbs").query();
        then(crumbs.getChildren()).hasSize(3);
        then(((Button) crumbs.getChildren().get(0)).getText()).isEqualTo("Conversation");
        then(((Button) crumbs.getChildren().get(2)).getText()).isEqualTo("#2 second");
    }

    @Test
    void breadcrumbs_follow_the_active_chat() {
        interact(() -> {
            canvas.addChat("first", new Pane());
            canvas.addChat("second", new Pane());
            canvas.select(canvas.chats().get(0));
        });

        final javafx.scene.layout.HBox crumbs = (javafx.scene.layout.HBox) lookup("#breadcrumbs").query();
        then(((Button) crumbs.getChildren().get(2)).getText()).isEqualTo("#1 first");
    }

    @Test
    void zoom_buttons_change_the_zoom_and_its_label() {
        clickOn("#zoomOut");
        then(canvas.zoom()).isEqualTo(0.9);
        then(((Label) lookup("#zoomLabel").query()).getText()).isEqualTo("90%");

        clickOn("#zoomIn");
        clickOn("#zoomIn");
        then(canvas.zoom()).isEqualTo(1.1);

        clickOn("#zoomReset");
        then(canvas.zoom()).isEqualTo(1);
    }
}
