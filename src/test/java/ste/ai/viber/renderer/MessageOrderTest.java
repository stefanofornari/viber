/*
 * Copyright 2026 the original author or authors from the Viber project
 * (https://stefanofornari.github.io/viber).
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package ste.ai.viber.renderer;

import static org.assertj.core.api.BDDAssertions.then;

import java.util.List;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;
import org.testfx.util.WaitForAsyncUtils;
import ste.ai.viber.cli.ViberApplication;
import ste.llm.chat.model.Chat;
import ste.llm.chat.model.Conversation;
import ste.llm.chat.model.ThoughtMessage;
import ste.llm.chat.model.PromptMessage;
import ste.llm.chat.model.ReplyMessage;

@org.junit.jupiter.api.extension.ExtendWith(ste.ai.viber.cli.TestNameLogger.class)
class MessageOrderTest extends ApplicationTest {

    @Override
    public void start(Stage stage) {
        ViberApplication.HOST = new javafx.application.HostServices();
        stage.setScene(new Scene(new StackPane(), 400, 300));
        stage.show();
    }

    @Test
    void newest_on_top_shows_the_latest_message_first() throws Exception {
        final ChatPaneController controller = chatPane();
        final PromptMessage prompt = new PromptMessage("question");
        final ReplyMessage reply = new ReplyMessage("answer");

        interact(() -> {
            controller.messageOrder(MessageOrder.NEWEST_ON_TOP);
            controller.appendMessage(prompt);
            controller.appendMessage(reply);
        });
        WaitForAsyncUtils.waitForFxEvents();

        then(texts(controller)).containsExactly("answer", "question");
    }

    @Test
    void changing_the_order_reverses_the_existing_messages_without_losing_any() throws Exception {
        final ChatPaneController controller = chatPane();

        interact(() -> {
            controller.appendMessage(new PromptMessage("one"));
            controller.appendMessage(new ThoughtMessage("two"));
            controller.appendMessage(new ReplyMessage("three"));
        });
        WaitForAsyncUtils.waitForFxEvents();
        then(texts(controller)).containsExactly("one", "two", "three");

        interact(() -> controller.messageOrder(MessageOrder.NEWEST_ON_TOP));
        then(texts(controller)).containsExactly("three", "two", "one");

        interact(() -> controller.messageOrder(MessageOrder.NEWEST_ON_TOP));
        then(texts(controller)).containsExactly("three", "two", "one");

        interact(() -> controller.messageOrder(MessageOrder.NEWEST_AT_BOTTOM));
        then(texts(controller)).containsExactly("one", "two", "three");
    }

    @Test
    void streaming_message_grows_in_place_at_the_top() throws Exception {
        final ChatPaneController controller = chatPane();

        interact(() -> {
            controller.messageOrder(MessageOrder.NEWEST_ON_TOP);
            controller.appendMessage(new PromptMessage("question"));
            controller.appendMessage(new ReplyMessage("first"));
            controller.appendMessage(new ReplyMessage("second"));
        });
        WaitForAsyncUtils.waitForFxEvents();

        then(texts(controller)).hasSize(2);
        then(texts(controller).get(0)).contains("first").contains("second");
        then(texts(controller).get(1)).isEqualTo("question");
    }

    @Test
    void embedded_renderer_shows_newest_message_at_the_bottom() throws Exception {
        final GUIRenderer renderer = new GUIRenderer();
        final Chat chat = new Chat(new PromptMessage("question"));
        chat.addMessage(new ReplyMessage("answer"));

        interact(() -> renderer.render(new Conversation().addChat(chat)));
        WaitForAsyncUtils.waitForFxEvents();

        then(renderer.messageOrder()).isEqualTo(MessageOrder.NEWEST_AT_BOTTOM);
        then(renderer.chats().getFirst().messageOrder()).isEqualTo(MessageOrder.NEWEST_AT_BOTTOM);
        then(texts(renderer.controllerOf(renderer.chats().getFirst()))).containsExactly("question", "answer");
    }

    @Test
    void renderer_order_applies_to_open_and_new_chats() throws Exception {
        final GUIRenderer renderer = new GUIRenderer();
        final Chat open = new Chat(new PromptMessage("open question"));
        open.addMessage(new ReplyMessage("open answer"));
        final Chat next = new Chat(new PromptMessage("next question"));
        next.addMessage(new ReplyMessage("next answer"));

        interact(() -> renderer.render(new Conversation().addChat(open)));
        WaitForAsyncUtils.waitForFxEvents();
        interact(() -> renderer.messageOrder(MessageOrder.NEWEST_ON_TOP));
        interact(() -> renderer.render(next));
        WaitForAsyncUtils.waitForFxEvents();

        then(renderer.messageOrder()).isEqualTo(MessageOrder.NEWEST_ON_TOP);
        then(texts(renderer.controllerOf(renderer.chats().get(0)))).containsExactly("open answer", "open question");
        then(texts(renderer.controllerOf(renderer.chats().get(1)))).containsExactly("next answer", "next question");
        then(renderer.chats()).extracting(ChatCanvas.ChatColumn::messageOrder)
            .containsExactly(MessageOrder.NEWEST_ON_TOP, MessageOrder.NEWEST_ON_TOP);
    }

    private ChatPaneController chatPane() throws Exception {
        final FXMLLoader loader = new FXMLLoader(ChatPaneController.class.getResource("ChatPane.fxml"));
        loader.load();
        return loader.getController();
    }

    private List<String> texts(ChatPaneController controller) {
        return controller.messagesContainerChildren().stream()
            .map(this::textOf)
            .toList();
    }

    private String textOf(Node pane) {
        return ((MessagePane) pane).content();
    }
}
