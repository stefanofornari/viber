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
}
