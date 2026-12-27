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

import org.junit.jupiter.api.Test;
import org.testfx.util.WaitForAsyncUtils;
import ste.ai.viber.cli.ViberApplication;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenThrownBy;

import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.json.JSONObject;
import ste.llm.chat.model.Chat;
import ste.llm.chat.model.ChatMessage;
import ste.llm.chat.model.Conversation;
import ste.llm.chat.model.PromptMessage;
import ste.llm.chat.model.ReplyMessage;
import ste.llm.chat.model.ThoughtMessage;
import ste.llm.chat.model.ToolExecutionMessage;
import ste.llm.chat.model.ToolInvocationMessage;
import ste.llm.tools.InvocationJSONObject;

@org.junit.jupiter.api.extension.ExtendWith(ste.ai.viber.cli.TestNameLogger.class)
class GUIRendererTest extends org.testfx.framework.junit5.ApplicationTest {

    @Override
    public void start(Stage stage) {
        ViberApplication.HOST = new javafx.application.HostServices();
        stage.setScene(ste.ai.viber.test.FXTestSupport.styled(new Scene(new StackPane(), 700, 500)));
        stage.show();
    }


    @Test
    void renders_conversation_with_one_chat() throws Exception {
        GUIRenderer renderer = new GUIRenderer();
        Chat chat = new Chat(new PromptMessage("Hello"));
        chat.addMessage(new ReplyMessage("Hi there"));

        interact(() -> renderer.render(new Conversation().addChat(chat)));
        WaitForAsyncUtils.waitForFxEvents();

        then(renderer).isInstanceOf(ChatCanvas.class);
        then(renderer.chats()).hasSize(1);
        then(renderer.chats().get(0).title()).isEqualTo("Hello");
    }

    @Test
    void renders_conversation_with_multiple_chats_in_order() throws Exception {
        GUIRenderer renderer = new GUIRenderer();
        Conversation conversation = new Conversation()
            .addChat(new Chat(new PromptMessage("A")))
            .addChat(new Chat(new PromptMessage("B")));

        interact(() -> renderer.render(conversation));
        WaitForAsyncUtils.waitForFxEvents();

        then(renderer.chats()).extracting(ChatCanvas.ChatColumn::title).containsExactly("A", "B");
        then(renderer.activeChat()).isSameAs(renderer.chats().get(1));
    }

    @Test
    void renders_message_in_the_column_owned_by_its_chat() throws Exception {
        GUIRenderer renderer = new GUIRenderer();
        Chat firstChat = new Chat(new PromptMessage("A"));
        Chat secondChat = new Chat(new PromptMessage("B"));
        interact(() -> renderer.render(new Conversation().addChat(firstChat).addChat(secondChat)));
        WaitForAsyncUtils.waitForFxEvents();

        ChatPaneController firstPane = renderer.controllerOf(renderer.chats().get(0));
        ChatPaneController secondPane = renderer.controllerOf(renderer.chats().get(1));
        int firstMessageCount = firstPane.messagesContainerChildren().size();
        int secondMessageCount = secondPane.messagesContainerChildren().size();
        ReplyMessage reply = new ReplyMessage("reply to A");
        firstChat.addMessage(reply);

        interact(() -> renderer.render(firstChat, reply));
        WaitForAsyncUtils.waitForFxEvents();

        then(firstPane.messagesContainerChildren()).hasSize(firstMessageCount + 1);
        then(secondPane.messagesContainerChildren()).hasSize(secondMessageCount);
    }

    @Test
    void renders_conversation_with_different_message_types() throws Exception {
        GUIRenderer renderer = new GUIRenderer();
        Chat chat = new Chat(new PromptMessage("prompt"));
        chat.addMessage(new ReplyMessage("reply"));
        chat.addMessage(new ThoughtMessage("thought"));
        chat.addMessage(new ToolInvocationMessage(new InvocationJSONObject("tool", new JSONObject("{\"args\":\"\"}"))));
        chat.addMessage(new ToolExecutionMessage("result"));
        Conversation conversation = new Conversation().addChat(chat);

        interact(() -> {
            renderer.render(conversation);
        });
        WaitForAsyncUtils.waitForFxEvents();

        then(renderer).isNotNull();
    }

    @Test
    void renders_empty_conversation() throws Exception {
        GUIRenderer renderer = new GUIRenderer();

        interact(() -> renderer.render(new Conversation()));
        WaitForAsyncUtils.waitForFxEvents();

        then(renderer.chats()).hasSize(1);
        then(renderer.chats().get(0).title()).isEqualTo("New chat");
        then(renderer.controllerOf(renderer.chats().get(0)).messagesContainerChildren()).isEmpty();
    }

    @Test
    void first_chat_reuses_the_empty_chat_column() throws Exception {
        GUIRenderer renderer = new GUIRenderer();
        interact(() -> renderer.render(new Conversation()));
        WaitForAsyncUtils.waitForFxEvents();
        ChatCanvas.ChatColumn emptyColumn = renderer.chats().get(0);

        interact(() -> renderer.render(new Chat(new PromptMessage("Hello"))));
        WaitForAsyncUtils.waitForFxEvents();

        then(renderer.chats()).containsExactly(emptyColumn);
        then(emptyColumn.title()).isEqualTo("Hello");
        then(renderer.controllerOf(emptyColumn).messagesContainerChildren()).hasSize(1);
    }

    @Test
    void idle_chat_shows_no_activity_indicator() throws Exception {
        GUIRenderer renderer = new GUIRenderer();

        interact(() -> renderer.render(new Conversation().addChat(new Chat(new PromptMessage("A")))));
        WaitForAsyncUtils.waitForFxEvents();

        then(renderer.chats().get(0).busy()).isFalse();
    }

    @Test
    void ring_is_shown_only_while_its_chat_communicates() throws Exception {
        GUIRenderer renderer = new GUIRenderer();
        Chat first = new Chat(new PromptMessage("A"));
        Chat second = new Chat(new PromptMessage("B"));
        interact(() -> renderer.render(new Conversation().addChat(first).addChat(second)));
        WaitForAsyncUtils.waitForFxEvents();

        interact(() -> renderer.communicating(first, true));
        WaitForAsyncUtils.waitForFxEvents();

        then(renderer.chats().get(0).busy()).isTrue();
        then(renderer.chats().get(1).busy()).isFalse();

        interact(() -> renderer.communicating(first, false));
        WaitForAsyncUtils.waitForFxEvents();

        then(renderer.chats().get(0).busy()).isFalse();
    }

    @Test
    void ring_survives_a_rebuild_of_the_conversation() throws Exception {
        GUIRenderer renderer = new GUIRenderer();
        Chat chat = new Chat(new PromptMessage("A"));
        Conversation conversation = new Conversation().addChat(chat);
        interact(() -> renderer.render(conversation));
        interact(() -> renderer.communicating(chat, true));

        interact(() -> renderer.render(conversation));
        WaitForAsyncUtils.waitForFxEvents();

        then(renderer.chats().get(0).busy()).isTrue();
    }

    @Test
    void messages_of_the_manual_actor_go_to_the_selected_chat_not_to_the_last_one() throws Exception {
        GUIRenderer renderer = new GUIRenderer();
        Chat first = new Chat(new PromptMessage("first"));
        Chat second = new Chat(new PromptMessage("second"));
        Conversation conversation = new Conversation().addChat(first).addChat(second);
        ste.ai.viber.actor.FXActor actor = new ste.ai.viber.actor.FXActor(conversation, renderer);
        interact(() -> renderer.render(conversation));
        WaitForAsyncUtils.waitForFxEvents();
        interact(() -> renderer.select(renderer.chats().get(0)));
        final int firstCount = renderer.controllerOf(renderer.chats().get(0)).messagesContainerChildren().size();
        final int secondCount = renderer.controllerOf(renderer.chats().get(1)).messagesContainerChildren().size();

        interact(() -> actor.addReply("for the first"));
        WaitForAsyncUtils.waitForFxEvents();

        then(first.messages()).extracting(ChatMessage::content).contains("for the first");
        then(second.messages()).extracting(ChatMessage::content).doesNotContain("for the first");
        then(renderer.controllerOf(renderer.chats().get(0)).messagesContainerChildren()).hasSize(firstCount + 1);
        then(renderer.controllerOf(renderer.chats().get(1)).messagesContainerChildren()).hasSize(secondCount);
    }

    @Test
    void selected_chat_is_the_active_column() throws Exception {
        GUIRenderer renderer = new GUIRenderer();
        Chat first = new Chat(new PromptMessage("A"));
        Chat second = new Chat(new PromptMessage("B"));
        interact(() -> renderer.render(new Conversation().addChat(first).addChat(second)));
        WaitForAsyncUtils.waitForFxEvents();

        then(renderer.selectedChat()).isSameAs(second);

        interact(() -> renderer.select(renderer.chats().get(0)));

        then(renderer.selectedChat()).isSameAs(first);
    }

    @Test
    void forget_button_confirms_before_calling_handler_and_removing_its_column() throws Exception {
        GUIRenderer renderer = new GUIRenderer();
        Chat forgottenChat = new Chat(new PromptMessage("A"));
        Chat remainingChat = new Chat(new PromptMessage("B"));
        AtomicReference<Chat> handledChat = new AtomicReference<>();
        renderer.forgetHandler(chat -> {
            handledChat.set(chat);
            return true;
        });
        interact(() -> renderer.render(new Conversation().addChat(forgottenChat).addChat(remainingChat)));
        WaitForAsyncUtils.waitForFxEvents();
        ChatCanvas.ChatColumn forgotten = renderer.chats().get(0);
        ChatCanvas.ChatColumn remaining = renderer.chats().get(1);

        interact(forgetButton(renderer, 0)::fire);
        WaitForAsyncUtils.waitForFxEvents();

        AtomicReference<DialogPane> confirmation = new AtomicReference<>();
        interact(() -> confirmation.set(dialogPaneWithContent("completely discarded")));
        then(handledChat.get()).isNull();
        then(renderer.chats()).containsExactly(forgotten, remaining);

        interact(() -> dialogButton(confirmation.get(), "Forget").fire());
        WaitForAsyncUtils.waitForFxEvents();

        then(handledChat.get()).isSameAs(forgottenChat);
        then(renderer.chats()).containsExactly(remaining);
    }

    @Test
    void declining_forget_confirmation_preserves_the_chat_and_skips_handler() throws Exception {
        GUIRenderer renderer = new GUIRenderer();
        AtomicReference<Chat> handledChat = new AtomicReference<>();
        renderer.forgetHandler(candidate -> {
            handledChat.set(candidate);
            return true;
        });
        interact(() -> renderer.render(new Conversation().addChat(new Chat(new PromptMessage("A")))));
        WaitForAsyncUtils.waitForFxEvents();

        interact(forgetButton(renderer, 0)::fire);
        WaitForAsyncUtils.waitForFxEvents();
        AtomicReference<DialogPane> confirmation = new AtomicReference<>();
        interact(() -> confirmation.set(dialogPaneWithContent("completely discarded")));
        interact(() -> ((Button) confirmation.get().lookupButton(ButtonType.CANCEL)).fire());
        WaitForAsyncUtils.waitForFxEvents();

        then(handledChat.get()).isNull();
        then(renderer.chats()).hasSize(1);
    }

    @Test
    void dismissing_forget_confirmation_preserves_the_chat_and_skips_handler() throws Exception {
        GUIRenderer renderer = new GUIRenderer();
        AtomicReference<Chat> handledChat = new AtomicReference<>();
        renderer.forgetHandler(candidate -> {
            handledChat.set(candidate);
            return true;
        });
        interact(() -> renderer.render(new Conversation().addChat(new Chat(new PromptMessage("A")))));
        WaitForAsyncUtils.waitForFxEvents();

        interact(forgetButton(renderer, 0)::fire);
        WaitForAsyncUtils.waitForFxEvents();
        AtomicReference<DialogPane> confirmation = new AtomicReference<>();
        interact(() -> confirmation.set(dialogPaneWithContent("completely discarded")));
        interact(() -> confirmation.get().getScene().getWindow().hide());
        WaitForAsyncUtils.waitForFxEvents();

        then(handledChat.get()).isNull();
        then(renderer.chats()).hasSize(1);
    }

    private Button forgetButton(GUIRenderer renderer, int index) {
        interact(() -> {
            if (renderer.getScene() == null) {
                ste.ai.viber.test.FXTestSupport.styled(new Scene(new StackPane(renderer), 700, 500));
                renderer.applyCss();
                renderer.layout();
            }
        });
        return (Button) renderer.lookupAll("#forget").toArray()[index];
    }

    private DialogPane dialogPaneWithContent(String content) {
        return Window.getWindows().stream()
            .filter(Window::isShowing)
            .filter(window -> window.getScene() != null)
            .map(window -> window.getScene().getRoot().lookup(".dialog-pane"))
            .filter(DialogPane.class::isInstance)
            .map(DialogPane.class::cast)
            .filter(dialog -> dialog.getContentText().contains(content))
            .findFirst()
            .orElseThrow();
    }

    private Button dialogButton(DialogPane dialogPane, String text) {
        return dialogPane.getButtonTypes().stream()
            .filter(buttonType -> buttonType.getText().equals(text))
            .map(dialogPane::lookupButton)
            .map(Button.class::cast)
            .findFirst()
            .orElseThrow();
    }

    @Test
    void render_throws_on_null_conversation() {
        GUIRenderer renderer = new GUIRenderer();
        thenThrownBy(() -> renderer.render((Conversation) null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("conversation must not be null");
    }

    @Test
    void renderChat_throws_on_null_chat() {
        GUIRenderer renderer = new GUIRenderer();
        thenThrownBy(() -> renderer.render((Chat) null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("chat must not be null");
    }

    @Test
    void renderMessage_throws_on_null_message() {
        GUIRenderer renderer = new GUIRenderer();
        thenThrownBy(() -> renderer.render((ChatMessage) null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("message must not be null");
    }

    @Test
    void context_bar_follows_the_usage_of_its_chat() throws Exception {
        GUIRenderer renderer = new GUIRenderer();
        Chat first = new Chat(new PromptMessage("A"));
        Chat second = new Chat(new PromptMessage("B"));
        first.modelName("gpt-4o");
        second.modelName("gpt-4o");
        interact(() -> renderer.render(new Conversation().addChat(first).addChat(second)));
        WaitForAsyncUtils.waitForFxEvents();

        then(renderer.chats().get(0).context()).isEqualTo(0.0);

        Thread worker = new Thread(() -> {
            first.tokenUsage(new ste.llm.chat.model.ChatTokenUsage(32000, 10, 32010, 32000));
            second.tokenUsage(new ste.llm.chat.model.ChatTokenUsage(76800, 10, 76810, 76800));
        });
        worker.start();
        worker.join();
        WaitForAsyncUtils.waitForFxEvents();

        then(renderer.chats().get(0).context()).isEqualTo(0.25);
        then(renderer.chats().get(1).context()).isEqualTo(0.60);
    }

    @Test
    void context_bar_is_hidden_for_a_model_with_unknown_limit() throws Exception {
        GUIRenderer renderer = new GUIRenderer();
        Chat chat = new Chat(new PromptMessage("A"));
        chat.modelName("my-local-model");
        interact(() -> renderer.render(new Conversation().addChat(chat)));
        WaitForAsyncUtils.waitForFxEvents();

        then(renderer.chats().get(0).context()).isNegative();
    }

    @Test
    void chat_usage_survives_a_rebuild_of_the_conversation() throws Exception {
        GUIRenderer renderer = new GUIRenderer();
        Chat chat = new Chat(new PromptMessage("A"));
        Conversation conversation = new Conversation().addChat(chat);
        interact(() -> renderer.render(conversation));
        WaitForAsyncUtils.waitForFxEvents();
        ste.ai.viber.usage.ChatUsage usage = renderer.usageOf(chat);

        interact(() -> renderer.render(conversation));
        WaitForAsyncUtils.waitForFxEvents();

        then(renderer.usageOf(chat)).isSameAs(usage);
        then(renderer.usageOf(null)).isNull();
    }
}
