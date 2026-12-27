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

import javafx.application.HostServices;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.TitledPane;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.stage.Stage;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;
import org.testfx.util.WaitForAsyncUtils;
import ste.ai.viber.cli.ViberApplication;
import ste.fx.control.actiontitledpane.ActionTitledPane;
import ste.llm.chat.model.ChatMessage;
import ste.llm.chat.model.ErrorMessage;
import ste.llm.chat.model.PromptMessage;
import ste.llm.chat.model.ReplyMessage;
import ste.llm.chat.model.ToolExecutionMessage;
import ste.llm.chat.model.ToolInvocationMessage;
import ste.llm.tools.InvocationJSONObject;

import static org.assertj.core.api.BDDAssertions.then;

@org.junit.jupiter.api.extension.ExtendWith(ste.ai.viber.cli.TestNameLogger.class)
class MessageActionsTest extends ApplicationTest {

    private Stage stage;
    private ChatPaneController controller;

    @Override
    public void start(Stage stage) throws Exception {
        this.stage = stage;
        ViberApplication.HOST = new HostServices();
        FXMLLoader loader = new FXMLLoader(getClass().getResource("ChatPane.fxml"));
        Parent root = loader.load();
        controller = loader.getController();
        stage.setScene(ste.ai.viber.test.FXTestSupport.styled(new Scene(root, 400, 600)));
        stage.show();
    }

    @Test
    void copy_takes_the_content_of_the_message() {
        append(new PromptMessage("hello **world**\nsecond line"));

        then(copy(0)).isEqualTo("hello **world**\nsecond line");
    }

    @Test
    void copy_takes_all_the_messages_collapsed_in_the_pane_joined_by_new_lines() {
        append(new PromptMessage("question"), new ReplyMessage("one"), new ReplyMessage("two"));

        then(copy(1)).isEqualTo("one\ntwo");
        then(copy(0)).isEqualTo("question");
    }

    @Test
    void copy_takes_what_has_been_received_so_far() {
        append(new ReplyMessage("one"));
        then(copy(0)).isEqualTo("one");

        append(new ReplyMessage("two"));
        then(copy(0)).isEqualTo("one\ntwo");
    }

    @Test
    void copy_does_not_expand_or_collapse_the_pane() {
        append(new ReplyMessage("reply"), new ErrorMessage("failure", null));

        copy(0);
        copy(1);

        then(pane(0).isExpanded()).isTrue();
        then(pane(1).isExpanded()).isFalse();
    }

    @Test
    void copy_takes_the_invocation_only_while_the_tool_is_running() {
        ToolInvocationMessage invocation = invocation("SomeTool", "param", "value");
        append(invocation);

        then(copy(0)).isEqualTo(invocation.content());
    }

    @Test
    void copy_takes_the_invocation_followed_by_the_result() {
        ToolInvocationMessage invocation = invocation("SomeTool", "param", "value");
        append(invocation, new ToolExecutionMessage("result"));

        then(copy(0)).isEqualTo(invocation.content() + "\nresult");
    }

    @Test
    void copy_takes_the_responses_without_the_questions() {
        append(
            invocation("AskQuestion", "question", "name?"), new ToolExecutionMessage("Ste"),
            invocation("AskQuestion", "question", "city?"), new ToolExecutionMessage("Rome")
        );

        then(copy(0)).isEqualTo("Ste\nRome");
    }

    private ToolInvocationMessage invocation(String tool, String argument, String value) {
        return new ToolInvocationMessage(
            new InvocationJSONObject(tool, new JSONObject().put(argument, value))
        );
    }

    private void append(ChatMessage... messages) {
        interact(() -> {
            for (ChatMessage message : messages) {
                controller.appendMessage(message);
            }
        });
        WaitForAsyncUtils.waitForFxEvents();
    }

    private TitledPane pane(int index) {
        return (TitledPane) controller.messagesContainerChildren().get(index);
    }

    private String copy(int index) {
        final String[] copied = new String[1];
        interact(() -> {
            final ClipboardContent empty = new ClipboardContent();
            empty.putString("");
            Clipboard.getSystemClipboard().setContent(empty);

            ((ActionTitledPane) pane(index)).actions().stream()
                .filter(CopyButton.class::isInstance)
                .map(CopyButton.class::cast)
                .findFirst().orElseThrow()
                .fire();

            copied[0] = Clipboard.getSystemClipboard().getString();
        });
        return copied[0];
    }
}
