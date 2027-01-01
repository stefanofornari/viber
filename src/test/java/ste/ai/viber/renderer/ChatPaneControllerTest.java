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
import org.testfx.framework.junit5.ApplicationTest;
import org.testfx.util.WaitForAsyncUtils;
import javafx.application.HostServices;
import javafx.stage.Stage;
import ste.ai.viber.cli.ViberApplication;

import static org.assertj.core.api.BDDAssertions.then;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Region;
import javafx.event.Event;
import ste.llm.chat.model.ErrorMessage;
import ste.llm.chat.model.ReplyMessage;
import ste.llm.chat.model.ToolInvocationMessage;
import ste.llm.chat.model.ToolExecutionMessage;
import ste.llm.tools.InvocationJSONObject;
import org.json.JSONObject;
import static ste.uzzo.agent.tools.AskTools.ASK_QUESTION;

@org.junit.jupiter.api.extension.ExtendWith(ste.ai.viber.cli.TestNameLogger.class)
class ChatPaneControllerTest extends ApplicationTest {

    private Stage stage;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        ViberApplication.HOST = new HostServices();
        stage.setScene(new Scene(new VBox(), 250, 180));
        stage.show();
    }

    @Test
    void mouse_wheel_scrolls_nested_message_content_before_chat() throws Exception {
        ScrollPanes panes = createChatWithNestedContent(1000, 1000);
        then(panes.nested().getVmax()).isGreaterThan(panes.nested().getVmin());
        then(panes.chat().getVmax()).isGreaterThan(panes.chat().getVmin());

        interact(() -> fireScroll(panes.nested().getContent(), 0, -40));

        then(panes.nested().getVvalue()).isGreaterThan(panes.nested().getVmin());
        then(panes.chat().getVvalue()).isEqualTo(panes.chat().getVmin());

        interact(() -> {
            panes.nested().setVvalue(panes.nested().getVmax() - 0.01);
            fireScroll(panes.nested().getContent(), 0, -40);
        });

        then(panes.nested().getVvalue()).isEqualTo(panes.nested().getVmax());
        then(panes.chat().getVvalue()).isEqualTo(panes.chat().getVmin());

        interact(() -> fireScroll(panes.nested().getContent(), 0, -40));

        then(panes.chat().getVvalue()).isGreaterThan(panes.chat().getVmin());
    }

    @Test
    void horizontal_wheel_scrolls_content_without_falling_back_to_vertical() throws Exception {
        ScrollPanes panes = createChatWithNestedContent(1000, 80);
        then(panes.nested().getHmax()).isGreaterThan(panes.nested().getHmin());

        interact(() -> fireScroll(panes.nested().getContent(), 40, 0));

        then(panes.nested().getHvalue()).isGreaterThan(panes.nested().getHmin());
        then(panes.nested().getVvalue()).isEqualTo(panes.nested().getVmin());
        then(panes.chat().getVvalue()).isEqualTo(panes.chat().getVmin());
    }

    @Test
    void horizontal_wheel_is_ignored_when_content_does_not_overflow_horizontally() throws Exception {
        ScrollPanes panes = createChatWithNestedContent(100, 80);

        interact(() -> fireScroll(panes.nested().getContent(), 40, 0));

        then(panes.nested().getHvalue()).isEqualTo(panes.nested().getHmin());
        then(panes.chat().getVvalue()).isEqualTo(panes.chat().getVmin());
    }

    @Test
    void mouse_wheel_scrolls_chat_when_not_over_nested_content() throws Exception {
        ScrollPanes panes = createChatWithNestedContent(1000, 1000);

        interact(() -> fireScroll(panes.chat().getContent(), 0, -40));

        then(panes.chat().getVvalue()).isGreaterThan(panes.chat().getVmin());
        then(panes.nested().getVvalue()).isEqualTo(panes.nested().getVmin());
    }

    @Test
    void mouse_wheel_scrolls_ancestor_scroll_pane_after_chat_reaches_its_limit() throws Exception {
        ScrollPanes[] panes = new ScrollPanes[1];
        interact(() -> {
            try {
                ChatPaneFixture fixture = loadChatPane();
                VBox outerContent = new VBox(fixture.root(), createTallContent());
                ScrollPane outer = new ScrollPane(outerContent);
                outer.setPrefViewportHeight(150);
                stage.setScene(ste.ai.viber.test.FXTestSupport.styled(new Scene(outer, 250, 180)));
                stage.sizeToScene();
                layout(outer);
                layout(fixture.root());
                panes[0] = new ScrollPanes(fixture.controller().chatScrollPane(), outer, fixture.controller());
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });

        ScrollPane chat = panes[0].chat();
        ScrollPane outer = panes[0].nested();
        // let the pending follow-latest scroll settle, then start from the top like the other tests
        WaitForAsyncUtils.waitForFxEvents();
        interact(() -> chat.setVvalue(chat.getVmin()));
        then(outer.getVmax()).isGreaterThan(outer.getVmin());

        interact(() -> fireScroll(chat, 0, -40));

        then(chat.getVvalue()).isEqualTo(chat.getVmin());
        then(outer.getVvalue()).isGreaterThan(outer.getVmin());
    }

    private Region createContent(double height) {
        Region content = new Region();
        content.setMinSize(150, height);
        content.setPrefSize(150, height);
        return content;
    }

    private Region createTallContent() {
        Region content = new Region();
        content.setMinSize(150, 600);
        content.setPrefSize(150, 600);
        return content;
    }

    private ScrollPanes createChatWithNestedContent(double contentWidth, double contentHeight) throws Exception {
        ScrollPanes[] result = new ScrollPanes[1];
        interact(() -> {
            try {
                ChatPaneFixture fixture = loadChatPane();
                ScrollPane nested = createScrollablePane(contentWidth, contentHeight);
                nested.setPrefViewportWidth(150);
                nested.setPrefViewportHeight(100);
                nested.setPrefSize(170, 120);
                fixture.controller().addMessage(nested);
                fixture.controller().addMessage(createTallContent());
                stage.setScene(ste.ai.viber.test.FXTestSupport.styled(new Scene(fixture.root(), 250, 180)));
                stage.sizeToScene();
                layout(fixture.root());
                nested.layout();
                result[0] = new ScrollPanes(fixture.controller().chatScrollPane(), nested, fixture.controller());
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        WaitForAsyncUtils.waitForFxEvents();
        interact(() -> result[0].chat().setVvalue(result[0].chat().getVmin()));
        return result[0];
    }

    private ChatPaneFixture loadChatPane() throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("ChatPane.fxml"));
        Parent root = loader.load();
        return new ChatPaneFixture(root, loader.getController());
    }

    private void layout(Parent node) {
        node.applyCss();
        node.layout();
    }

    private ScrollPane createScrollablePane(double width, double height) {
        Region content = new Region();
        content.setMinSize(width, height);
        content.setPrefSize(width, height);
        return new ScrollPane(content);
    }

    private void fireScroll(Node target, double deltaX, double deltaY) {
        Event.fireEvent(target, new ScrollEvent(
            ScrollEvent.SCROLL,
            0, 0, 0, 0,
            false, false, false, false,
            true, false,
            deltaX, deltaY, deltaX, deltaY,
            ScrollEvent.HorizontalTextScrollUnits.NONE, 0,
            ScrollEvent.VerticalTextScrollUnits.NONE, 0,
            0, null
        ));
    }

    private record ScrollPanes(ScrollPane chat, ScrollPane nested, ChatPaneController controller) {
    }

    private record ChatPaneFixture(Parent root, ChatPaneController controller) {
    }

    @Test
    void ask_tool_invocation_is_not_shown_in_chat_pane() throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("ChatPane.fxml"));
        Parent root = loader.load();
        ChatPaneController controller = loader.getController();

        ToolInvocationMessage invocation = new ToolInvocationMessage(
            new InvocationJSONObject(ASK_QUESTION, new JSONObject().put("question", "What is your name?"))
        );

        then(controller.messagesContainerChildren()).isEmpty();

        interact(() -> controller.appendMessage(invocation));
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.messagesContainerChildren()).isEmpty();
    }

    @Test
    void ask_tool_execution_result_uses_tool_response_pane_and_consecutive_responses_append() throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("ChatPane.fxml"));
        Parent root = loader.load();
        ChatPaneController controller = loader.getController();

        ToolInvocationMessage invocation = new ToolInvocationMessage(
            new InvocationJSONObject(ASK_QUESTION, new JSONObject().put("question", "Q1?"))
        );
        ToolInvocationMessage secondInvocation = new ToolInvocationMessage(
            new InvocationJSONObject(ASK_QUESTION, new JSONObject().put("question", "Q2?"))
        );
        interact(() -> {
            controller.appendMessage(invocation);
            controller.appendMessage(new ToolExecutionMessage("answer"));
            controller.appendMessage(secondInvocation);
            controller.appendMessage(new ToolExecutionMessage("second answer"));
        });
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.messagesContainerChildren()).hasSize(1);
        then(controller.messagesContainerChildren().getFirst()).isInstanceOf(MessagePane.class);
        MessagePane pane = (MessagePane) controller.messagesContainerChildren().getFirst();
        then(pane.getText()).isEqualTo("VIBER / TOOL_EXECUTION_RESPONSE");
        then(pane.isExpanded()).isFalse();
        then(pane.getStyleClass()).contains("message-tool-response").doesNotContain("message-tool");
        then(pane.content()).isEqualTo(
            "▷ *Q1?*  \n&nbsp;&nbsp;&nbsp;&nbsp;answer"
                + "\n\n▷ *Q2?*  \n&nbsp;&nbsp;&nbsp;&nbsp;second answer"
        );
    }

    @Test
    void regular_tool_invocation_adds_tool_message_pane() throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("ChatPane.fxml"));
        Parent root = loader.load();
        ChatPaneController controller = loader.getController();

        ToolInvocationMessage invocation = new ToolInvocationMessage(
            new InvocationJSONObject("SomeOtherTool", new JSONObject().put("param", "value"))
        );

        then(controller.messagesContainerChildren()).isEmpty();

        interact(() -> controller.appendMessage(invocation));
        WaitForAsyncUtils.waitForFxEvents();

        // Regular tool invocations should add a ToolMessagePane
        then(controller.messagesContainerChildren()).hasSize(1);
        then(controller.messagesContainerChildren().get(0)).isInstanceOf(ToolMessagePane.class);
        then(((ToolMessagePane) controller.messagesContainerChildren().get(0)).getText()).isEqualTo("SomeOtherTool");
    }

    @Test
    void regular_tool_execution_collapses_tool_message_pane() throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("ChatPane.fxml"));
        Parent root = loader.load();
        ChatPaneController controller = loader.getController();
        ToolInvocationMessage invocation = new ToolInvocationMessage(
            new InvocationJSONObject("SomeOtherTool", new JSONObject().put("param", "value"))
        );

        interact(() -> {
            controller.appendMessage(invocation);
            controller.appendMessage(new ToolExecutionMessage("result"));
        });
        WaitForAsyncUtils.waitForFxEvents();

        ToolMessagePane pane = (ToolMessagePane) controller.messagesContainerChildren().getFirst();
        then(pane.isExpanded()).isFalse();
        then(pane.getText()).isEqualTo("SomeOtherTool ✔");
    }

    @Test
    void regular_tool_execution_error_collapses_tool_message_pane_and_marks_failure() throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("ChatPane.fxml"));
        Parent root = loader.load();
        ChatPaneController controller = loader.getController();
        interact(() -> stage.setScene(ste.ai.viber.test.FXTestSupport.styled(new Scene(root))));
        WaitForAsyncUtils.waitForFxEvents();
        ToolInvocationMessage invocation = new ToolInvocationMessage(
            new InvocationJSONObject("SomeOtherTool", new JSONObject().put("param", "value"))
        );

        interact(() -> {
            controller.appendMessage(invocation);
            controller.appendMessage(new ReplyMessage("intermediate response"));
            controller.appendMessage(new ErrorMessage("execution failed", null));
        });
        WaitForAsyncUtils.waitForFxEvents();

        ToolMessagePane pane = (ToolMessagePane) controller.messagesContainerChildren().getFirst();
        then(pane.isExpanded()).isFalse();
        then(pane.getText()).isEqualTo("SomeOtherTool ✘");
        then(pane.resultContent()).isEqualTo("execution failed");
        then(controller.messagesContainerChildren()).hasSize(2);
    }

    @Test
    void ask_single_choice_invocation_is_not_shown_in_chat_pane() throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("ChatPane.fxml"));
        Parent root = loader.load();
        ChatPaneController controller = loader.getController();

        ToolInvocationMessage invocation = new ToolInvocationMessage(
            new InvocationJSONObject("AskSingleChoice", new JSONObject()
                .put("question", "Choose platform")
                .put("options", new String[]{"Web", "Mobile", "Desktop"})
            )
        );
        interact(() -> controller.appendMessage(invocation));
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.messagesContainerChildren()).isEmpty();
    }

    @Test
    void chat_scrolls_to_the_latest_message_when_content_overflows_the_viewport() throws Exception {
        ChatPaneFixture[] fixture = new ChatPaneFixture[1];
        interact(() -> {
            try {
                fixture[0] = loadChatPane();
                stage.setScene(ste.ai.viber.test.FXTestSupport.styled(new Scene(fixture[0].root(), 250, 180)));
                stage.sizeToScene();
                layout(fixture[0].root());
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        ScrollPane chat = fixture[0].controller().chatScrollPane();

        // one message at a time, so that the content grows from fitting to overflowing the viewport
        for (int i = 0; i < 6; i++) {
            interact(() -> fixture[0].controller().addMessage(createContent(60)));
            WaitForAsyncUtils.waitForFxEvents();
        }

        then(chat.getContent().getLayoutBounds().getHeight()).isGreaterThan(chat.getViewportBounds().getHeight());
        then(chat.getVvalue()).isEqualTo(chat.getVmax());
    }

    @Test
    void chat_does_not_scroll_to_new_messages_when_the_user_scrolled_up() throws Exception {
        ScrollPanes panes = createChatWithNestedContent(100, 80);
        ScrollPane chat = panes.chat();
        interact(() -> chat.setVvalue(chat.getVmin()));
        WaitForAsyncUtils.waitForFxEvents();

        interact(() -> {
            ((VBox) chat.getContent()).getChildren().add(createTallContent());
        });
        WaitForAsyncUtils.waitForFxEvents();

        then(chat.getVvalue()).isEqualTo(chat.getVmin());
    }

    @Test
    void new_messages_indicator_appears_when_new_content_arrives_after_scrolling_up() throws Exception {
        ScrollPanes panes = createChatWithNestedContent(100, 80);
        ScrollPane chat = panes.chat();
        interact(() -> chat.setVvalue(chat.getVmax()));
        WaitForAsyncUtils.waitForFxEvents();
        then(chat.getVmax()).isGreaterThan(chat.getVmin());
        then(chat.getVvalue()).isEqualTo(chat.getVmax());
        interact(() -> chat.setVvalue(chat.getVmin()));
        WaitForAsyncUtils.waitForFxEvents();
        then(chat.getVvalue()).isEqualTo(chat.getVmin());
        double scrollOffset = verticalScrollOffset(chat);
        interact(() -> panes.controller().addMessage(createContent(60)));
        WaitForAsyncUtils.waitForFxEvents();

        Button indicator = (Button) chat.getScene().getRoot().lookup(".new-messages-indicator");
        then(indicator).isNotNull();
        then(indicator.isVisible()).isTrue();
        then(indicator.getText()).isEqualTo("New messages");
        then(Math.abs(verticalScrollOffset(chat) - scrollOffset)).isLessThan(1.0);
    }

    @Test
    void selecting_new_messages_indicator_scrolls_to_bottom_and_resumes_following() throws Exception {
        ChatPaneFixture fixture = loadChatPane();
        interact(() -> {
            stage.setScene(ste.ai.viber.test.FXTestSupport.styled(new Scene(fixture.root(), 250, 180)));
            layout(fixture.root());
            fixture.controller().addMessage(createTallContent());
        });
        WaitForAsyncUtils.waitForFxEvents();

        ScrollPane chat = (ScrollPane) fixture.root().lookup("#chatScrollPane");
        interact(() -> {
            layout(fixture.root());
            chat.layout();
            chat.setVvalue(chat.getVmax());
        });
        WaitForAsyncUtils.waitForFxEvents();
        interact(() -> chat.setVvalue(chat.getVmin()));
        WaitForAsyncUtils.waitForFxEvents();
        interact(() -> fixture.controller().addMessage(createContent(60)));
        WaitForAsyncUtils.waitForFxEvents();
        Button indicator = (Button) fixture.root().lookup(".new-messages-indicator");

        interact(indicator::fire);
        WaitForAsyncUtils.waitForFxEvents();

        then(indicator.isVisible()).isFalse();
        then(chat.getVvalue()).isEqualTo(chat.getVmax());

        interact(() -> fixture.controller().addMessage(createContent(60)));
        WaitForAsyncUtils.waitForFxEvents();
        then(chat.getVvalue()).isEqualTo(chat.getVmax());
        then(indicator.isVisible()).isFalse();
    }

    @Test
    void new_content_at_bottom_remains_auto_following_without_indicator() throws Exception {
        ChatPaneFixture fixture = loadChatPane();
        interact(() -> {
            stage.setScene(ste.ai.viber.test.FXTestSupport.styled(new Scene(fixture.root(), 250, 180)));
            layout(fixture.root());
            fixture.controller().addMessage(createTallContent());
        });
        WaitForAsyncUtils.waitForFxEvents();

        ScrollPane chat = (ScrollPane) fixture.root().lookup("#chatScrollPane");
        interact(() -> {
            layout(fixture.root());
            chat.layout();
        });
        interact(() -> chat.setVvalue(chat.getVmax()));
        WaitForAsyncUtils.waitForFxEvents();
        interact(() -> fixture.controller().addMessage(createContent(60)));
        WaitForAsyncUtils.waitForFxEvents();

        Button indicator = (Button) fixture.root().lookup(".new-messages-indicator");
        then(indicator.isVisible()).isFalse();
        then(chat.getVvalue()).isEqualTo(chat.getVmax());
    }

    @Test
    void growing_existing_message_at_bottom_keeps_following_without_showing_indicator() throws Exception {
        ChatPaneFixture fixture = loadChatPane();
        Region messageContent = createTallContent();
        interact(() -> {
            stage.setScene(ste.ai.viber.test.FXTestSupport.styled(new Scene(fixture.root(), 250, 180)));
            layout(fixture.root());
            fixture.controller().addMessage(messageContent);
        });
        WaitForAsyncUtils.waitForFxEvents();

        ScrollPane chat = fixture.controller().chatScrollPane();
        interact(() -> {
            layout(fixture.root());
            chat.layout();
            chat.setVvalue(chat.getVmax());
        });
        WaitForAsyncUtils.waitForFxEvents();

        interact(() -> {
            messageContent.setMinSize(150, 800);
            messageContent.setPrefSize(150, 800);
            layout(fixture.root());
        });
        WaitForAsyncUtils.waitForFxEvents();

        Button indicator = (Button) fixture.root().lookup(".new-messages-indicator");
        then(chat.getVvalue()).isEqualTo(chat.getVmax());
        then(indicator.isVisible()).isFalse();
    }

    private ScrollPane newestOnTopPane(ChatPaneFixture fixture) {
        interact(() -> {
            stage.setScene(ste.ai.viber.test.FXTestSupport.styled(new Scene(fixture.root(), 250, 180)));
            fixture.controller().messageOrder(MessageOrder.NEWEST_ON_TOP);
            layout(fixture.root());
            fixture.controller().addMessage(createTallContent());
        });
        WaitForAsyncUtils.waitForFxEvents();
        final ScrollPane chat = fixture.controller().chatScrollPane();
        interact(() -> {
            layout(fixture.root());
            chat.layout();
        });
        WaitForAsyncUtils.waitForFxEvents();
        return chat;
    }

    @Test
    void newest_on_top_follows_new_content_at_the_top_without_indicator() throws Exception {
        ChatPaneFixture fixture = loadChatPane();
        ScrollPane chat = newestOnTopPane(fixture);
        then(chat.getVvalue()).isEqualTo(chat.getVmin());

        interact(() -> fixture.controller().addMessage(createContent(60)));
        WaitForAsyncUtils.waitForFxEvents();

        Button indicator = (Button) fixture.root().lookup(".new-messages-indicator");
        then(chat.getVvalue()).isEqualTo(chat.getVmin());
        then(indicator.isVisible()).isFalse();
    }

    @Test
    void newest_on_top_shows_an_up_indicator_top_right_when_scrolled_away() throws Exception {
        ChatPaneFixture fixture = loadChatPane();
        ScrollPane chat = newestOnTopPane(fixture);
        interact(() -> chat.setVvalue(chat.getVmax()));
        WaitForAsyncUtils.waitForFxEvents();
        final double scrollOffset = verticalScrollOffset(chat);

        interact(() -> fixture.controller().addMessage(createContent(60)));
        WaitForAsyncUtils.waitForFxEvents();

        Button indicator = (Button) fixture.root().lookup(".new-messages-indicator");
        then(indicator.isVisible()).isTrue();
        then(javafx.scene.layout.StackPane.getAlignment(indicator)).isEqualTo(javafx.geometry.Pos.TOP_RIGHT);
        then(((org.kordamp.ikonli.javafx.FontIcon) indicator.getGraphic()).getIconCode())
            .isEqualTo(org.kordamp.ikonli.feather.Feather.ARROW_UP);
        then(Math.abs(verticalScrollOffset(chat) - scrollOffset)).isLessThan(1.0);
    }

    @Test
    void selecting_the_up_indicator_scrolls_to_the_top_and_resumes_following() throws Exception {
        ChatPaneFixture fixture = loadChatPane();
        ScrollPane chat = newestOnTopPane(fixture);
        interact(() -> chat.setVvalue(chat.getVmax()));
        WaitForAsyncUtils.waitForFxEvents();
        interact(() -> fixture.controller().addMessage(createContent(60)));
        WaitForAsyncUtils.waitForFxEvents();
        Button indicator = (Button) fixture.root().lookup(".new-messages-indicator");

        interact(indicator::fire);
        WaitForAsyncUtils.waitForFxEvents();

        then(indicator.isVisible()).isFalse();
        then(chat.getVvalue()).isEqualTo(chat.getVmin());
        interact(() -> fixture.controller().addMessage(createContent(60)));
        WaitForAsyncUtils.waitForFxEvents();
        then(chat.getVvalue()).isEqualTo(chat.getVmin());
        then(indicator.isVisible()).isFalse();
    }

    @Test
    void newest_at_bottom_keeps_the_down_indicator_bottom_right() throws Exception {
        ChatPaneFixture fixture = loadChatPane();
        Button indicator = (Button) fixture.root().lookup(".new-messages-indicator");

        then(javafx.scene.layout.StackPane.getAlignment(indicator)).isEqualTo(javafx.geometry.Pos.BOTTOM_RIGHT);
        then(((org.kordamp.ikonli.javafx.FontIcon) indicator.getGraphic()).getIconCode())
            .isEqualTo(org.kordamp.ikonli.feather.Feather.ARROW_DOWN);
    }

    private double verticalScrollOffset(ScrollPane scrollPane) {
        double range = scrollPane.getVmax() - scrollPane.getVmin();
        double overflow = scrollPane.getContent().getLayoutBounds().getHeight()
            - scrollPane.getViewportBounds().getHeight();
        return (scrollPane.getVvalue() - scrollPane.getVmin()) / range * overflow;
    }

    @Test
    void collapse_all_but_keeps_only_the_given_message_expanded() throws Exception {
        final ChatPaneFixture fixture = loadChatPane();
        final ste.llm.chat.model.PromptMessage first = new ste.llm.chat.model.PromptMessage("first prompt");
        final ste.llm.chat.model.ReplyMessage reply = new ste.llm.chat.model.ReplyMessage("a reply");
        final ste.llm.chat.model.PromptMessage second = new ste.llm.chat.model.PromptMessage("second prompt");
        fixture.controller().appendMessage(first);
        fixture.controller().appendMessage(reply);
        fixture.controller().appendMessage(second);
        WaitForAsyncUtils.waitForFxEvents();

        fixture.controller().collapseAllBut(first);
        WaitForAsyncUtils.waitForFxEvents();

        then(fixture.controller().messagePaneExpanded(first)).contains(true);
        then(fixture.controller().messagePaneExpanded(reply)).contains(false);
        then(fixture.controller().messagePaneExpanded(second)).contains(false);
    }
}
