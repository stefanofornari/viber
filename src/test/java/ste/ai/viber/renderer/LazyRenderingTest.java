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
import javafx.scene.web.WebView;
import javafx.stage.Stage;
import static org.assertj.core.api.BDDAssertions.then;
import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;
import org.testfx.util.WaitForAsyncUtils;
import ste.ai.viber.cli.ViberApplication;
import ste.llm.chat.model.PromptMessage;
import ste.llm.chat.model.ReplyMessage;
import ste.llm.chat.model.ThoughtMessage;

class LazyRenderingTest extends ApplicationTest {

    private ChatPaneController controller;

    @Override
    public void start(Stage stage) throws Exception {
        ViberApplication.HOST = new HostServices();
        FXMLLoader loader = new FXMLLoader(getClass().getResource("ChatPane.fxml"));
        Parent root = loader.load();
        controller = loader.getController();
        stage.setScene(ste.ai.viber.test.FXTestSupport.styled(new Scene(root, 400, 600)));
        stage.show();
    }

    @Test
    void a_collapsed_pane_is_rendered_when_expanded() {
        controller.appendMessage(new ThoughtMessage("first thought"));
        controller.appendMessage(new ThoughtMessage("second thought"));
        WaitForAsyncUtils.waitForFxEvents();

        then(lookup(".web-view").queryAll()).isEmpty();

        interact(() -> pane(0).setExpanded(true));
        WaitForAsyncUtils.waitForFxEvents();

        then(lookup(".web-view").queryAll()).hasSize(1);
        then(text()).contains("first thought").contains("second thought");
    }

    @Test
    void panes_collapsed_while_loading_a_chat_are_not_rendered() {
        final PromptMessage prompt = new PromptMessage("the prompt");
        interact(() -> {
            controller.appendMessage(prompt);
            controller.appendMessage(new ReplyMessage("the reply"));
            controller.collapseAllBut(prompt);
        });
        WaitForAsyncUtils.waitForFxEvents();

        then(lookup(".web-view").queryAll()).hasSize(1);
        then(text()).contains("the prompt");
    }

    private TitledPane pane(final int index) {
        return (TitledPane) controller.messagesContainerChildren().get(index);
    }

    private String text() {
        final String[] result = new String[1];
        interact(() -> result[0] = (String) lookup(".web-view").queryAs(WebView.class)
            .getEngine().executeScript("document.body.textContent"));
        return result[0];
    }
}
