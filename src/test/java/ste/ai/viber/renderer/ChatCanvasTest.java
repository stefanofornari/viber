package ste.ai.viber.renderer;

import java.util.concurrent.atomic.AtomicInteger;
import javafx.scene.Scene;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.BDDAssertions.then;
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
}
