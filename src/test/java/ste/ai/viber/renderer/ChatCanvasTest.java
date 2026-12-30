package ste.ai.viber.renderer;

import java.util.concurrent.atomic.AtomicInteger;
import javafx.scene.Scene;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.Assertions.within;
import static org.assertj.core.api.BDDAssertions.thenThrownBy;

@org.junit.jupiter.api.extension.ExtendWith(ste.ai.viber.cli.TestNameLogger.class)
class ChatCanvasTest extends org.testfx.framework.junit5.ApplicationTest {

    private ChatCanvas canvas;

    @Override
    public void start(Stage stage) {
        canvas = new ChatCanvas();
        stage.setScene(ste.ai.viber.test.FXTestSupport.styled(new Scene(new StackPane(canvas), 900, 500)));
        stage.show();
    }

    @Test
    void new_canvas_has_no_chats_and_no_active_chat() {
        then(canvas.chats()).isEmpty();
        then(canvas.activeChat()).isNull();
        then(canvas.lookup("#newChatSquare")).isNotNull();
    }

    @Test
    void added_chats_keep_their_order_and_the_last_one_is_active() {
        interact(() -> {
            canvas.addChat("first", new Pane());
            canvas.addChat("second", new Pane());
        });

        then(canvas.chats()).extracting(ChatCanvas.ChatColumn::title).containsExactly("first", "second");
        then(canvas.chats().get(1).number()).isEqualTo(2);
        then(canvas.activeChat()).isSameAs(canvas.chats().get(1));
    }

    @Test
    void canvas_shows_an_open_hand_that_closes_while_dragging_and_reopens_on_release() {
        final javafx.scene.Node viewport = canvas.lookup(".viewport");
        then(viewport.getCursor()).isEqualTo(javafx.scene.Cursor.OPEN_HAND);

        moveTo(canvas);
        press(javafx.scene.input.MouseButton.PRIMARY);
        moveBy(40, 0);
        then(viewport.getCursor()).isEqualTo(javafx.scene.Cursor.CLOSED_HAND);

        release(javafx.scene.input.MouseButton.PRIMARY);
        then(viewport.getCursor()).isEqualTo(javafx.scene.Cursor.OPEN_HAND);
    }

    @Test
    void new_chat_square_calls_the_handler() {
        final AtomicInteger calls = new AtomicInteger();
        interact(() -> canvas.newChatHandler(calls::incrementAndGet));

        clickOn("#newChatSquare");

        then(calls.get()).isEqualTo(1);
    }

    @Test
    void collapsing_a_chat_turns_it_into_a_square_and_moves_the_active_chat() {
        interact(() -> {
            canvas.addChat("first", new Pane());
            canvas.addChat("second", new Pane());
            canvas.chats().get(1).collapsed(true);
        });

        then(canvas.chats().get(1).collapsed()).isTrue();
        then(canvas.chats().get(0).collapsed()).isFalse();
        then(canvas.activeChat()).isSameAs(canvas.chats().get(0));
    }

    @Test
    void focus_collapses_the_other_chats_and_a_second_focus_restores_them() {
        interact(() -> {
            canvas.addChat("first", new Pane());
            canvas.addChat("second", new Pane());
            canvas.addChat("third", new Pane());
        });

        interact(() -> ((javafx.scene.control.Button) canvas.lookupAll("#focus").toArray()[1]).fire());
        then(canvas.focusMode()).isTrue();
        then(canvas.chats()).extracting(ChatCanvas.ChatColumn::collapsed)
            .containsExactly(true, false, true);

        interact(() -> ((javafx.scene.control.Button) canvas.lookupAll("#focus").toArray()[1]).fire());
        then(canvas.focusMode()).isFalse();
        then(canvas.chats()).extracting(ChatCanvas.ChatColumn::collapsed)
            .containsOnly(false);
    }

    @Test
    void removing_the_active_chat_activates_a_neighbour() {
        interact(() -> {
            canvas.addChat("first", new Pane());
            canvas.addChat("second", new Pane());
            canvas.remove(canvas.chats().get(1));
        });

        then(canvas.chats()).hasSize(1);
        then(canvas.activeChat().title()).isEqualTo("first");
    }

    @Test
    void chat_without_title_is_rejected() {
        thenThrownBy(() -> canvas.addChat(" ", new Pane())).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void new_chat_square_is_half_the_size_of_a_collapsed_chat_and_has_a_plus_icon() {
        final javafx.scene.control.Button newChat = (javafx.scene.control.Button) canvas.lookup("#newChatSquare");

        then(newChat.getPrefWidth()).isEqualTo(ChatCanvas.SQUARE_SIZE / 2);
        then(newChat.getPrefHeight()).isEqualTo(ChatCanvas.SQUARE_SIZE / 2);
        then(newChat.getGraphic()).isNotNull();
    }

    @Test
    void action_tab_has_square_buttons_in_order_with_tooltips() {
        interact(() -> canvas.addChat("first", new Pane()));

        final javafx.scene.layout.VBox actions = (javafx.scene.layout.VBox) canvas.lookup(".chat-actions");

        then(actions.getChildren()).extracting(n -> n.getId())
            .containsExactly("focus", "collapse", "wrapUp", "summarize", "forget");
        for (javafx.scene.Node node : actions.getChildren()) {
            final javafx.scene.control.Button button = (javafx.scene.control.Button) node;
            then(button.getTooltip()).isNotNull();
            then(button.getMinWidth()).isEqualTo(button.getMinHeight());
        }
        then(((javafx.scene.control.Button) canvas.lookup("#wrapUp")).getTooltip().getText()).contains("TODO");
        then(((javafx.scene.control.Button) canvas.lookup("#summarize")).getTooltip().getText()).contains("TODO");
    }

    @Test
    void centering_the_last_chat_puts_it_in_the_middle_of_the_canvas() {
        addChats(5);

        center(canvas.chats().getLast());

        then(middleOf(canvas.chats().getLast())).isCloseTo(canvas.getViewportBounds().getWidth() / 2, within(2.0));
    }

    @Test
    void centering_a_chat_works_when_the_canvas_is_zoomed() {
        addChats(5);
        interact(() -> canvas.zoom(0.7));

        center(canvas.chats().getLast());

        then(middleOf(canvas.chats().getLast())).isCloseTo(canvas.getViewportBounds().getWidth() / 2, within(2.0));
    }

    @Test
    void centering_a_chat_scrolls_the_canvas_back_to_the_top() {
        interact(() -> {
            final Pane tall = new Pane();
            tall.setPrefHeight(2000);
            canvas.addChat("tall", tall);
            canvas.addChat("second", new Pane());
        });
        org.testfx.util.WaitForAsyncUtils.waitForFxEvents();
        interact(() -> canvas.setVvalue(1));

        center(canvas.chats().getLast());

        then(canvas.getVvalue()).isZero();
    }

    @Test
    void the_only_chat_of_the_canvas_stays_on_the_left() {
        addChats(1);

        center(canvas.chats().getLast());

        then(canvas.getHvalue()).isZero();
        then(canvas.getContent().getLayoutBounds().getWidth()).isLessThanOrEqualTo(canvas.getViewportBounds().getWidth());
    }

    private void addChats(int count) {
        interact(() -> {
            for (int i = 0; i < count; i++) {
                canvas.addChat("chat " + i, new Pane());
            }
        });
        org.testfx.util.WaitForAsyncUtils.waitForFxEvents();
    }

    private void center(ChatCanvas.ChatColumn column) {
        interact(() -> canvas.center(column));
        org.testfx.util.WaitForAsyncUtils.waitForFxEvents();
    }

    // horizontal position of the middle of a chat in the canvas
    private double middleOf(ChatCanvas.ChatColumn column) {
        final javafx.geometry.Bounds bounds = column.view().localToScene(column.view().getLayoutBounds());
        return canvas.sceneToLocal(bounds).getCenterX();
    }

    @Test
    void zoom_is_limited_to_its_range() {
        interact(() -> canvas.zoom(5));
        then(canvas.zoom()).isEqualTo(ChatCanvas.MAX_ZOOM);

        interact(() -> canvas.zoom(0.01));
        then(canvas.zoom()).isEqualTo(ChatCanvas.MIN_ZOOM);
    }

    @Test
    void listeners_are_notified_when_chats_or_active_chat_change() {
        final AtomicInteger calls = new AtomicInteger();
        interact(() -> {
            canvas.onChange(calls::incrementAndGet);
            canvas.addChat("first", new Pane());
        });
        final int afterAdd = calls.get();

        interact(() -> canvas.chats().get(0).title("renamed"));

        then(afterAdd).isGreaterThan(0);
        then(calls.get()).isGreaterThan(afterAdd);
    }

    @Test
    void show_expands_a_collapsed_chat_and_makes_it_active() {
        interact(() -> {
            canvas.addChat("first", new Pane());
            canvas.addChat("second", new Pane());
            canvas.chats().get(0).collapsed(true);
        });

        interact(() -> canvas.show(canvas.chats().get(0)));

        then(canvas.chats().get(0).collapsed()).isFalse();
        then(canvas.activeChat()).isSameAs(canvas.chats().get(0));
    }

    @Test
    void show_ends_focus_mode() {
        interact(() -> {
            canvas.addChat("first", new Pane());
            canvas.addChat("second", new Pane());
            ((javafx.scene.control.Button) canvas.lookupAll("#focus").toArray()[1]).fire();
        });
        then(canvas.focusMode()).isTrue();

        interact(() -> canvas.show(canvas.chats().get(0)));

        then(canvas.focusMode()).isFalse();
        then(canvas.chats()).extracting(ChatCanvas.ChatColumn::collapsed).containsOnly(false);
    }

    @Test
    void a_chat_keeps_the_default_cursor_over_the_grab_cursor_of_the_canvas() {
        interact(() -> canvas.addChat("first", new Pane()));

        then(canvas.chats().get(0).content().getParent().getParent().getParent().getCursor())
            .isEqualTo(javafx.scene.Cursor.DEFAULT);
    }

    @Test
    void new_chat_square_keeps_the_default_cursor_over_the_grab_cursor_of_the_canvas() {
        then(canvas.lookup("#newChatSquare").getCursor()).isEqualTo(javafx.scene.Cursor.DEFAULT);
    }

    @Test
    void new_chat_square_has_no_tooltip() {
        then(((javafx.scene.control.Button) canvas.lookup("#newChatSquare")).getTooltip()).isNull();
    }

    private Pane content(double height) {
        final Pane pane = new Pane();
        resize(pane, height);
        return pane;
    }

    private void resize(Pane pane, double height) {
        pane.setPrefHeight(height);
        pane.setMinHeight(height);
    }

    private void grow(Pane pane, double height) {
        interact(() -> resize(pane, height));
        org.testfx.util.WaitForAsyncUtils.waitForFxEvents();
    }

    @Test
    void new_content_of_the_active_chat_scrolls_the_canvas_to_its_bottom_when_following() {
        final Pane pane = content(300);
        interact(() -> canvas.addChat("first", pane));
        org.testfx.util.WaitForAsyncUtils.waitForFxEvents();
        then(canvas.getVvalue()).isEqualTo(0);

        grow(pane, 1500);

        then(canvas.getVvalue()).isGreaterThan(0.9);
        then(canvas.activeChat().moreBelow()).isFalse();
    }

    @Test
    void new_content_shows_the_marker_and_does_not_scroll_when_the_user_scrolled_back() {
        final Pane pane = content(1500);
        interact(() -> canvas.addChat("first", pane));
        org.testfx.util.WaitForAsyncUtils.waitForFxEvents();
        interact(() -> canvas.setVvalue(0));

        grow(pane, 1800);

        then(canvas.getVvalue()).isEqualTo(0);
        then(canvas.activeChat().moreBelow()).isTrue();
    }

    @Test
    void the_marker_scrolls_to_the_bottom_of_its_chat_and_disappears() {
        final Pane pane = content(1500);
        interact(() -> canvas.addChat("first", pane));
        org.testfx.util.WaitForAsyncUtils.waitForFxEvents();
        interact(() -> canvas.setVvalue(0));
        grow(pane, 1800);

        interact(() -> canvas.activeChat().showLatest());
        org.testfx.util.WaitForAsyncUtils.waitForFxEvents();

        then(canvas.getVvalue()).isGreaterThan(0.9);
        then(canvas.activeChat().moreBelow()).isFalse();
        grow(pane, 2100);
        then(canvas.getVvalue()).isGreaterThan(0.9);
    }

    @Test
    void the_marker_stays_just_above_the_bottom_of_the_canvas_wherever_the_canvas_is_scrolled() {
        final Pane pane = content(3000);
        interact(() -> canvas.addChat("first", pane));
        org.testfx.util.WaitForAsyncUtils.waitForFxEvents();
        interact(() -> canvas.setVvalue(0));
        grow(pane, 4000);
        final javafx.scene.Node marker = canvas.lookup("#moreBelow");

        final double[] bottoms = new double[3];
        int i = 0;
        for (double vvalue : new double[] {0, 0.3, 0.6}) {
            interact(() -> canvas.setVvalue(vvalue));
            org.testfx.util.WaitForAsyncUtils.waitForFxEvents();

            then(canvas.activeChat().moreBelow()).isTrue();
            bottoms[i++] = marker.getBoundsInParent().getMaxY();
        }
        then(bottoms[1]).isCloseTo(bottoms[0], org.assertj.core.api.Assertions.within(1.0));
        then(bottoms[2]).isCloseTo(bottoms[0], org.assertj.core.api.Assertions.within(1.0));
        then(bottoms[0]).isCloseTo(canvas.getHeight() - 12, org.assertj.core.api.Assertions.within(3.0));
    }

    private double scrolledPixels() {
        final double hidden = canvas.getContent().getLayoutBounds().getHeight() - canvas.getViewportBounds().getHeight();
        return canvas.getVvalue() * hidden;
    }

    private Pane newestOnTopChat(double height) {
        final Pane pane = content(height);
        interact(() -> canvas.addChat("first", pane).messageOrder(MessageOrder.NEWEST_ON_TOP));
        org.testfx.util.WaitForAsyncUtils.waitForFxEvents();
        return pane;
    }

    @Test
    void newest_on_top_follows_new_content_at_the_top() {
        final Pane pane = newestOnTopChat(1500);
        then(canvas.getVvalue()).isLessThan(0.01);

        grow(pane, 1800);

        then(canvas.getVvalue()).isLessThan(0.01);
        then(canvas.activeChat().moreAbove()).isFalse();
        then(canvas.activeChat().moreBelow()).isTrue();
    }

    @Test
    void newest_on_top_shows_an_up_marker_at_the_top_when_scrolled_away() {
        final Pane pane = newestOnTopChat(1500);
        interact(() -> canvas.setVvalue(1));
        final double scrolled = scrolledPixels();

        grow(pane, 1800);

        then(scrolledPixels()).isCloseTo(scrolled, org.assertj.core.api.Assertions.within(1.0));
        then(canvas.activeChat().moreAbove()).isTrue();
        then(canvas.activeChat().moreBelow()).isTrue();
        final javafx.scene.control.Button marker = (javafx.scene.control.Button) canvas.lookup("#moreAbove");
        then(marker).isNotNull();
        then(((org.kordamp.ikonli.javafx.FontIcon) marker.getGraphic()).getIconCode())
            .isEqualTo(org.kordamp.ikonli.feather.Feather.ARROW_UP);
        then(marker.getBoundsInParent().getMinY()).isCloseTo(12, org.assertj.core.api.Assertions.within(3.0));
    }

    @Test
    void the_up_marker_scrolls_to_the_top_and_following_resumes() {
        final Pane pane = newestOnTopChat(1500);
        interact(() -> canvas.setVvalue(1));
        grow(pane, 1800);

        interact(() -> canvas.activeChat().showLatest());
        org.testfx.util.WaitForAsyncUtils.waitForFxEvents();

        then(canvas.getVvalue()).isLessThan(0.05);
        then(canvas.activeChat().moreAbove()).isFalse();
        grow(pane, 2100);
        then(canvas.getVvalue()).isLessThan(0.05);
        then(canvas.activeChat().moreAbove()).isFalse();
    }

    @Test
    void newest_at_bottom_shows_an_up_marker_to_the_oldest_end() {
        final Pane pane = content(1500);
        interact(() -> canvas.addChat("first", pane));
        org.testfx.util.WaitForAsyncUtils.waitForFxEvents();
        grow(pane, 1800);

        then(canvas.getVvalue()).isGreaterThan(0.9);
        then(canvas.activeChat().moreAbove()).isTrue();
        then(canvas.activeChat().moreBelow()).isFalse();
        final javafx.scene.control.Button marker = (javafx.scene.control.Button) canvas.lookup("#moreAbove");
        then(((org.kordamp.ikonli.javafx.FontIcon) marker.getGraphic()).getIconCode())
            .isEqualTo(org.kordamp.ikonli.feather.Feather.ARROW_UP);
        then(marker.getBoundsInParent().getMinY()).isCloseTo(12, org.assertj.core.api.Assertions.within(3.0));
    }

    @Test
    void newest_on_top_shows_a_down_marker_to_the_oldest_end() {
        newestOnTopChat(1500);

        then(canvas.getVvalue()).isLessThan(0.01);
        then(canvas.activeChat().moreBelow()).isTrue();
        then(canvas.activeChat().moreAbove()).isFalse();
        final javafx.scene.control.Button marker = (javafx.scene.control.Button) canvas.lookup("#moreBelow");
        then(((org.kordamp.ikonli.javafx.FontIcon) marker.getGraphic()).getIconCode())
            .isEqualTo(org.kordamp.ikonli.feather.Feather.ARROW_DOWN);
        then(marker.getBoundsInParent().getMaxY()).isCloseTo(canvas.getHeight() - 12, org.assertj.core.api.Assertions.within(3.0));
    }

    @Test
    void both_markers_show_when_both_ends_are_out_of_view() {
        final Pane pane = content(4000);
        interact(() -> canvas.addChat("first", pane));
        org.testfx.util.WaitForAsyncUtils.waitForFxEvents();

        interact(() -> canvas.setVvalue(0.5));
        org.testfx.util.WaitForAsyncUtils.waitForFxEvents();

        then(canvas.activeChat().moreAbove()).isTrue();
        then(canvas.activeChat().moreBelow()).isTrue();
    }

    @Test
    void the_oldest_end_marker_scrolls_to_it_and_stops_following() {
        final Pane pane = content(1500);
        interact(() -> canvas.addChat("first", pane));
        org.testfx.util.WaitForAsyncUtils.waitForFxEvents();
        grow(pane, 1800);

        interact(() -> ((javafx.scene.control.Button) canvas.lookup("#moreAbove")).fire());
        org.testfx.util.WaitForAsyncUtils.waitForFxEvents();

        then(canvas.getVvalue()).isLessThan(0.05);
        then(canvas.activeChat().moreAbove()).isFalse();
        then(canvas.activeChat().moreBelow()).isTrue();
        grow(pane, 2100);
        then(canvas.getVvalue()).isLessThan(0.05);
    }

    @Test
    void the_oldest_end_marker_scrolls_to_the_bottom_for_newest_on_top() {
        newestOnTopChat(1500);

        interact(() -> canvas.activeChat().showOldest());
        org.testfx.util.WaitForAsyncUtils.waitForFxEvents();

        then(canvas.getVvalue()).isGreaterThan(0.95);
        then(canvas.activeChat().moreBelow()).isFalse();
        then(canvas.activeChat().moreAbove()).isTrue();
    }

    @Test
    void changing_the_order_moves_following_to_the_new_end() {
        final Pane pane = content(1500);
        interact(() -> canvas.addChat("first", pane));
        org.testfx.util.WaitForAsyncUtils.waitForFxEvents();
        grow(pane, 1800);
        then(canvas.getVvalue()).isGreaterThan(0.9);

        interact(() -> canvas.activeChat().messageOrder(MessageOrder.NEWEST_ON_TOP));
        org.testfx.util.WaitForAsyncUtils.waitForFxEvents();

        then(canvas.getVvalue()).isLessThan(0.05);
        grow(pane, 2100);
        then(canvas.getVvalue()).isLessThan(0.05);
        then(canvas.activeChat().moreAbove()).isFalse();

        interact(() -> canvas.activeChat().messageOrder(MessageOrder.NEWEST_AT_BOTTOM));
        org.testfx.util.WaitForAsyncUtils.waitForFxEvents();

        then(canvas.getVvalue()).isGreaterThan(0.9);
        then(canvas.activeChat().moreBelow()).isFalse();
    }

    @Test
    void the_marker_disappears_when_the_user_scrolls_back_to_the_bottom() {
        final Pane pane = content(1500);
        interact(() -> canvas.addChat("first", pane));
        org.testfx.util.WaitForAsyncUtils.waitForFxEvents();
        interact(() -> canvas.setVvalue(0));
        grow(pane, 1800);
        then(canvas.activeChat().moreBelow()).isTrue();

        interact(() -> canvas.setVvalue(1));

        then(canvas.activeChat().moreBelow()).isFalse();
    }

    @Test
    void each_chat_shows_the_marker_only_while_its_own_bottom_is_below_the_view() {
        final Pane tall = content(1500);
        final Pane shortOne = content(300);
        interact(() -> {
            canvas.addChat("tall", tall);
            canvas.addChat("short", shortOne);
        });
        org.testfx.util.WaitForAsyncUtils.waitForFxEvents();
        interact(() -> canvas.setVvalue(0));

        then(canvas.chats().get(0).moreBelow()).isTrue();
        then(canvas.chats().get(1).moreBelow()).isFalse();

        // an inactive chat is not followed: its new content ends below the view
        interact(() -> canvas.select(canvas.chats().get(0)));
        grow(shortOne, 1800);

        then(canvas.chats().get(1).moreBelow()).isTrue();
    }

    @Test
    void the_marker_follows_the_scroll_of_the_canvas_without_new_content() {
        final Pane pane = content(1500);
        interact(() -> canvas.addChat("first", pane));
        org.testfx.util.WaitForAsyncUtils.waitForFxEvents();

        interact(() -> canvas.setVvalue(0));
        then(canvas.activeChat().moreBelow()).isTrue();

        interact(() -> canvas.setVvalue(1));
        then(canvas.activeChat().moreBelow()).isFalse();

        interact(() -> canvas.setVvalue(0.2));
        then(canvas.activeChat().moreBelow()).isTrue();
    }

    @Test
    void the_marker_is_hidden_when_the_chat_is_collapsed() {
        final Pane pane = content(1500);
        interact(() -> canvas.addChat("first", pane));
        org.testfx.util.WaitForAsyncUtils.waitForFxEvents();
        interact(() -> canvas.setVvalue(0));
        then(canvas.activeChat().moreBelow()).isTrue();

        interact(() -> canvas.activeChat().collapsed(true));

        then(canvas.chats().get(0).moreBelow()).isFalse();
    }

    @Test
    void new_content_of_an_inactive_chat_does_not_move_the_canvas() {
        final Pane first = content(300);
        final Pane second = content(300);
        interact(() -> {
            canvas.addChat("first", first);
            canvas.addChat("second", second);
        });
        org.testfx.util.WaitForAsyncUtils.waitForFxEvents();
        then(canvas.activeChat()).isSameAs(canvas.chats().get(1));

        grow(first, 1500);

        then(canvas.getVvalue()).isEqualTo(0);
        then(canvas.chats().get(0).moreBelow()).isTrue();
        then(canvas.chats().get(1).moreBelow()).isFalse();
    }

    @Test
    void a_chat_that_was_scrolled_back_does_not_follow_after_switching_to_it() {
        final Pane first = content(1500);
        final Pane second = content(300);
        interact(() -> {
            canvas.addChat("first", first);
            canvas.addChat("second", second);
        });
        org.testfx.util.WaitForAsyncUtils.waitForFxEvents();
        interact(() -> {
            canvas.setVvalue(0);
            canvas.select(canvas.chats().get(0));
        });

        grow(first, 1800);

        then(canvas.getVvalue()).isEqualTo(0);
        then(canvas.chats().get(0).moreBelow()).isTrue();
    }

    @Test
    void context_bar_is_hidden_until_a_fraction_is_known_without_shifting_the_layout() {
        interact(() -> canvas.addChat("first", new Pane()));
        final ChatCanvas.ChatColumn column = canvas.chats().get(0);
        final javafx.scene.control.ProgressBar bar =
            (javafx.scene.control.ProgressBar) canvas.lookup("#contextBar");

        then(bar.isVisible()).isFalse();
        then(bar.isManaged()).isTrue();

        interact(() -> column.context(0.25, "ctx 32k / 128k (25%)"));

        then(bar.isVisible()).isTrue();
        then(bar.getProgress()).isEqualTo(0.25);
        then(bar.getTooltip().getText()).isEqualTo("ctx 32k / 128k (25%)");
        then(column.context()).isEqualTo(0.25);

        interact(() -> column.context(-1, "ctx 1k"));

        then(bar.isVisible()).isFalse();
    }

    @Test
    void each_chat_has_its_own_context_bar() {
        interact(() -> {
            canvas.addChat("first", new Pane()).context(0.10, "a");
            canvas.addChat("second", new Pane()).context(0.60, "b");
        });

        then(canvas.lookupAll("#contextBar"))
            .extracting(n -> ((javafx.scene.control.ProgressBar) n).getProgress())
            .containsExactly(0.10, 0.60);
    }

    @Test
    void new_canvas_shows_no_background_pattern() {
        then(canvas.backgroundPattern()).isEqualTo(BackgroundPattern.NONE);
        then(patternImages()).isEmpty();
    }

    @Test
    void canvas_shows_the_selected_background_pattern() {
        for (final BackgroundPattern pattern: BackgroundPattern.values()) {
            if (pattern == BackgroundPattern.NONE) {
                continue;
            }
            interact(() -> canvas.backgroundPattern(pattern));

            then(canvas.backgroundPattern()).isEqualTo(pattern);
            then(patternImages()).hasSize(1);
            then(patternImages().get(0).getImage().getUrl()).endsWith(pattern.tile());
            then(patternImages().get(0).getRepeatX()).isEqualTo(javafx.scene.layout.BackgroundRepeat.REPEAT);
            then(patternImages().get(0).getRepeatY()).isEqualTo(javafx.scene.layout.BackgroundRepeat.REPEAT);
        }
    }

    @Test
    void background_pattern_can_be_turned_off() {
        interact(() -> canvas.backgroundPattern(BackgroundPattern.DOTS));
        interact(() -> canvas.backgroundPattern(BackgroundPattern.NONE));

        then(patternImages()).isEmpty();
    }

    @Test
    void background_pattern_stays_behind_opaque_chats() {
        interact(() -> {
            canvas.addChat("first", new Pane());
            canvas.backgroundPattern(BackgroundPattern.GRID);
        });

        final javafx.scene.layout.Region track = (javafx.scene.layout.Region) canvas.lookup(".chat-canvas-track");
        then(track.getBackground() == null || track.getBackground().getFills().stream()
            .allMatch(f -> f.getFill() == javafx.scene.paint.Color.TRANSPARENT)).isTrue();
        final javafx.scene.layout.Region column = (javafx.scene.layout.Region) canvas.lookup(".chat-column");
        then(column.getBackground().getFills()).anyMatch(f -> f.getFill().isOpaque());
    }

    @Test
    void background_pattern_rejects_null() {
        thenThrownBy(() -> canvas.backgroundPattern(null)).isInstanceOf(IllegalArgumentException.class);
    }

    private java.util.List<javafx.scene.layout.BackgroundImage> patternImages() {
        final javafx.scene.layout.Region viewport = (javafx.scene.layout.Region) canvas.lookup(".viewport");
        return viewport.getBackground() == null ? java.util.List.of() : viewport.getBackground().getImages();
    }
}
