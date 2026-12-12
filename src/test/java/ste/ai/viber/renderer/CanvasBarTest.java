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
        stage.setScene(ste.ai.viber.test.FXTestSupport.styled(new Scene(box, 1600, 500)));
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
        final javafx.scene.Node row = lookup("#breadcrumbs").query();
        then(row).isNotNull();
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
        then(bar.crumb("#1 first").getStyleClass()).contains("canvas-bar-button");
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
            barWidth(500);
            addChats(12);
        });
        WaitForAsyncUtils.waitForFxEvents();

        final javafx.scene.layout.Region row = (javafx.scene.layout.Region) lookup("#breadcrumbs").query();
        final java.util.List<String> visible = bar.visibleCrumbs();
        then(visible).isNotEmpty().hasSizeLessThan(bar.crumbs().size());
        then(java.util.Collections.indexOfSubList(bar.crumbs(), visible)).isGreaterThanOrEqualTo(0);
        for (String text : visible) {
            then(bar.crumb(text).getParent().getBoundsInParent().getMaxX()).isLessThanOrEqualTo(row.getWidth());
        }
    }

    @Test
    void resizing_the_window_recomputes_the_visible_crumbs() {
        interact(() -> {
            barWidth(500);
            addChats(12);
        });
        WaitForAsyncUtils.waitForFxEvents();
        final int narrow = bar.visibleCrumbs().size();

        interact(() -> barWidth(1500));
        WaitForAsyncUtils.waitForFxEvents();
        final int wide = bar.visibleCrumbs().size();

        interact(() -> barWidth(500));
        WaitForAsyncUtils.waitForFxEvents();

        then(wide).isGreaterThan(narrow);
        then(bar.visibleCrumbs()).hasSize(narrow);
    }

    @Test
    void scroll_buttons_are_hidden_when_all_the_crumbs_fit() {
        interact(() -> addChats(2));
        WaitForAsyncUtils.waitForFxEvents();

        then(lookup("#crumbPrevious").query().isVisible()).isFalse();
        then(lookup("#crumbNext").query().isVisible()).isFalse();
    }

    @Test
    void scroll_buttons_move_the_row_by_one_crumb_without_changing_the_active_chat() {
        interact(() -> {
            barWidth(500);
            addChats(12);
        });
        WaitForAsyncUtils.waitForFxEvents();
        interact(() -> canvas.select(canvas.chats().get(0)));
        WaitForAsyncUtils.waitForFxEvents();
        final ChatCanvas.ChatColumn active = canvas.activeChat();
        then(bar.visibleCrumbs().get(0)).isEqualTo("#1 conversation topic 1");

        clickOn("#crumbPrevious");

        then(bar.visibleCrumbs().get(0)).isEqualTo("Conversation");

        clickOn("#crumbNext");

        then(bar.visibleCrumbs().get(0)).isEqualTo("#1 conversation topic 1");
        then(canvas.activeChat()).isSameAs(active);
    }

    @Test
    void scroll_buttons_are_disabled_at_the_ends_of_the_row() {
        interact(() -> {
            barWidth(500);
            addChats(12);
        });
        WaitForAsyncUtils.waitForFxEvents();
        interact(() -> canvas.select(canvas.chats().get(0)));
        WaitForAsyncUtils.waitForFxEvents();
        clickOn("#crumbPrevious");

        then(lookup("#crumbPrevious").query().isDisabled()).isTrue();
        then(lookup("#crumbNext").query().isDisabled()).isFalse();

        interact(() -> canvas.select(canvas.chats().get(11)));
        WaitForAsyncUtils.waitForFxEvents();

        then(bar.visibleCrumbs()).contains("#12 conversation topic 12");
        then(lookup("#crumbNext").query().isDisabled()).isTrue();
        then(lookup("#crumbPrevious").query().isDisabled()).isFalse();
    }

    @Test
    void scroll_buttons_are_placed_next_to_the_visible_crumbs() {
        interact(() -> {
            barWidth(500);
            addChats(12);
        });
        WaitForAsyncUtils.waitForFxEvents();

        final javafx.scene.Node previous = lookup("#crumbPrevious").query();
        final javafx.scene.Node next = lookup("#crumbNext").query();
        final java.util.List<String> visible = bar.visibleCrumbs();
        final javafx.scene.Node first = bar.crumb(visible.get(0)).getParent();
        final javafx.scene.Node last = bar.crumb(visible.get(visible.size() - 1)).getParent();

        then(previous.getBoundsInParent().getMaxX()).isLessThanOrEqualTo(first.getBoundsInParent().getMinX());
        then(next.getBoundsInParent().getMinX() - last.getBoundsInParent().getMaxX()).isBetween(0.0, 8.0);
    }

    @Test
    void clicking_a_crumb_selects_the_chat_and_makes_it_bold() {
        interact(() -> addChats(3));
        WaitForAsyncUtils.waitForFxEvents();

        interact(((Button) bar.crumb("#1 conversation topic 1"))::fire);
        WaitForAsyncUtils.waitForFxEvents();

        then(canvas.activeChat()).isSameAs(canvas.chats().get(0));
        then(bar.crumb("#1 conversation topic 1")).isNotInstanceOf(Button.class);
    }

    @Test
    void clicking_the_crumb_of_a_collapsed_chat_expands_it() {
        interact(() -> {
            addChats(3);
            canvas.chats().get(1).collapsed(true);
        });
        WaitForAsyncUtils.waitForFxEvents();

        interact(((Button) bar.crumb("#2 conversation topic 2"))::fire);
        WaitForAsyncUtils.waitForFxEvents();

        then(canvas.chats().get(1).collapsed()).isFalse();
        then(canvas.activeChat()).isSameAs(canvas.chats().get(1));
    }

    @Test
    void clicking_a_crumb_ends_focus_mode() {
        interact(() -> {
            addChats(3);
            ((Button) canvas.lookupAll("#focus").toArray()[2]).fire();
        });
        then(canvas.focusMode()).isTrue();

        interact(((Button) bar.crumb("#1 conversation topic 1"))::fire);
        WaitForAsyncUtils.waitForFxEvents();

        then(canvas.focusMode()).isFalse();
        then(canvas.chats()).extracting(ChatCanvas.ChatColumn::collapsed).containsOnly(false);
        then(canvas.activeChat()).isSameAs(canvas.chats().get(0));
    }

    @Test
    void the_row_follows_the_active_chat_just_enough() {
        interact(() -> {
            barWidth(500);
            addChats(12);
        });
        WaitForAsyncUtils.waitForFxEvents();
        then(bar.visibleCrumbs()).contains("#12 conversation topic 12");

        interact(() -> canvas.select(canvas.chats().get(0)));
        WaitForAsyncUtils.waitForFxEvents();

        then(bar.visibleCrumbs()).contains("#1 conversation topic 1");

        final java.util.List<String> before = bar.visibleCrumbs();
        final String visibleOther = before.get(before.size() - 1);
        interact(() -> canvas.select(canvas.chats().stream()
            .filter(c -> visibleOther.equals("#" + c.number() + " " + c.title())).findFirst().orElseThrow()));
        WaitForAsyncUtils.waitForFxEvents();

        then(bar.visibleCrumbs()).containsExactlyElementsOf(before);
    }

    @Test
    void a_new_chat_comes_into_view() {
        interact(() -> {
            barWidth(500);
            addChats(12);
        });
        WaitForAsyncUtils.waitForFxEvents();
        interact(() -> canvas.select(canvas.chats().get(0)));
        WaitForAsyncUtils.waitForFxEvents();

        interact(() -> canvas.addChat("brand new", new Pane()));
        WaitForAsyncUtils.waitForFxEvents();

        then(bar.visibleCrumbs()).contains("#13 brand new");
    }

    private void barWidth(double width) {
        bar.setMinWidth(width);
        bar.setPrefWidth(width);
        bar.setMaxWidth(width);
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

    @Test
    void zoom_controls_are_one_group() {
        final javafx.scene.Node out = lookup("#zoomOut").query();
        final javafx.scene.Node fit = lookup("#zoomFit").query();

        then(out.getParent()).isSameAs(fit.getParent());
        then(out.getParent().getStyleClass()).contains("zoom-controls");
    }

    @Test
    void scroll_and_zoom_buttons_share_one_style_class() {
        for (String id : new String[] {"crumbPrevious", "crumbNext", "zoomOut", "zoomIn", "zoomReset", "zoomFit"}) {
            then(lookup("#" + id).query().getStyleClass()).as(id).contains("canvas-bar-button");
        }
    }
}
