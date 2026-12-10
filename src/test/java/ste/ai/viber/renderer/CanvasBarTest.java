package ste.ai.viber.renderer;

import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.testfx.util.WaitForAsyncUtils;
import static org.assertj.core.api.BDDAssertions.then;

@org.junit.jupiter.api.extension.ExtendWith(ste.ai.viber.cli.TestNameLogger.class)
class CanvasBarTest extends org.testfx.framework.junit5.ApplicationTest {

    private ChatCanvas canvas;
    private CanvasBar bar;
    private Stage stage;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        canvas = new ChatCanvas();
        bar = new CanvasBar(canvas);
        final VBox box = new VBox(bar, canvas);
        stage.setScene(ste.ai.viber.test.FXTestSupport.styled(new Scene(box, 900, 500)));
        stage.show();
    }

    @Test
    void breadcrumbs_show_the_conversation_label_and_one_crumb_per_chat() {
        interact(() -> {
            canvas.addChat("first", new Pane());
            canvas.addChat("second", new Pane());
        });

        then(bar.crumbs()).containsExactly("Conversation", "#1 first", "#2 second");
        then(bar.crumb("Conversation")).isNotInstanceOf(Button.class);
        then(lookup("#breadcrumbs").query()).isNotNull();
    }

    @Test
    void crumbs_follow_new_renamed_and_removed_chats() {
        interact(() -> canvas.addChat("first", new Pane()));
        then(bar.crumbs()).containsExactly("Conversation", "#1 first");

        interact(() -> canvas.addChat("New chat", new Pane()));
        then(bar.crumbs()).containsExactly("Conversation", "#1 first", "#2 New chat");

        interact(() -> canvas.chats().get(1).title("API design"));
        then(bar.crumbs()).containsExactly("Conversation", "#1 first", "#2 API design");

        interact(() -> canvas.remove(canvas.chats().get(0)));
        then(bar.crumbs()).containsExactly("Conversation", "#1 API design");
    }

    @Test
    void a_crumb_is_limited_in_width_and_has_the_full_title_in_a_tooltip() {
        final String title = "a very long title ".repeat(10).trim();
        interact(() -> canvas.addChat(title, new Pane()));

        final javafx.scene.control.Labeled crumb = bar.crumb("#1 " + title);

        then(crumb.getMaxWidth()).isEqualTo(CanvasBar.CRUMB_MAX_WIDTH);
        then(crumb.getTextOverrun()).isEqualTo(javafx.scene.control.OverrunStyle.ELLIPSIS);
        then(crumb.getTooltip().getText()).isEqualTo("#1 " + title);
    }

    @Test
    void the_active_chat_crumb_is_bold_and_not_clickable_while_the_others_are_buttons() {
        interact(() -> {
            canvas.addChat("first", new Pane());
            canvas.addChat("second", new Pane());
        });

        then(bar.crumb("#2 second")).isNotInstanceOf(Button.class);
        then(bar.crumb("#2 second").getStyleClass()).contains("current");
        then(bar.crumb("#2 second").isFocusTraversable()).isFalse();
        then(bar.crumb("#1 first")).isInstanceOf(Button.class);
        then(bar.crumb("#1 first").getStyleClass()).doesNotContain("current");
    }

    @Test
    void the_bold_crumb_moves_with_the_active_chat() {
        interact(() -> {
            canvas.addChat("first", new Pane());
            canvas.addChat("second", new Pane());
            canvas.select(canvas.chats().get(0));
        });

        then(bar.crumb("#1 first")).isNotInstanceOf(Button.class);
        then(bar.crumb("#1 first").getStyleClass()).contains("current");
        then(bar.crumb("#2 second")).isInstanceOf(Button.class);
    }

    @Test
    void all_the_crumbs_are_shown_when_they_fit() {
        interact(() -> {
            canvas.addChat("first", new Pane());
            canvas.addChat("second", new Pane());
        });
        WaitForAsyncUtils.waitForFxEvents();

        then(bar.visibleCrumbs()).containsExactlyElementsOf(bar.crumbs());
    }

    @Test
    void only_whole_crumbs_that_fit_are_shown_in_one_line() {
        interact(() -> {
            stage.setWidth(700);
            addChats(12);
        });
        WaitForAsyncUtils.waitForFxEvents();

        final javafx.scene.layout.Region row = (javafx.scene.layout.Region) lookup("#breadcrumbs").query();
        final java.util.List<String> visible = bar.visibleCrumbs();
        then(visible).isNotEmpty().hasSizeLessThan(bar.crumbs().size());
        then(visible).containsExactlyElementsOf(bar.crumbs().subList(0, visible.size()));
        for (String text : visible.subList(1, visible.size())) {
            then(bar.crumb(text).getParent().getBoundsInParent().getMaxX()).isLessThanOrEqualTo(row.getWidth());
        }
    }

    @Test
    void resizing_the_window_recomputes_the_visible_crumbs() {
        interact(() -> {
            stage.setWidth(700);
            addChats(12);
        });
        WaitForAsyncUtils.waitForFxEvents();
        final int narrow = bar.visibleCrumbs().size();

        interact(() -> stage.setWidth(1500));
        WaitForAsyncUtils.waitForFxEvents();
        final int wide = bar.visibleCrumbs().size();

        interact(() -> stage.setWidth(700));
        WaitForAsyncUtils.waitForFxEvents();

        then(wide).isGreaterThan(narrow);
        then(bar.visibleCrumbs()).hasSize(narrow);
    }

    private void addChats(int count) {
        for (int i = 1; i <= count; i++) {
            canvas.addChat("conversation topic " + i, new Pane());
        }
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
