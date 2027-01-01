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

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import javafx.application.HostServices;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.web.WebView;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;
import org.testfx.util.WaitForAsyncUtils;
import ste.ai.viber.cli.ViberApplication;
import ste.llm.chat.model.ReplyMessage;

import static org.assertj.core.api.BDDAssertions.then;

@org.junit.jupiter.api.extension.ExtendWith(ste.ai.viber.cli.TestNameLogger.class)
class StoryLinksTest extends ApplicationTest {

    private final List<String> opened = new ArrayList<>();
    private ChatPaneController controller;

    @Override
    public void start(Stage stage) throws Exception {
        ViberApplication.HOST = new HostServices();
        FXMLLoader loader = new FXMLLoader(getClass().getResource("ChatPane.fxml"));
        Parent root = loader.load();
        controller = loader.getController();
        controller.storyLinks(new StoryLinks(() -> Set.of("US-000007"), opened::add));
        stage.setScene(ste.ai.viber.test.FXTestSupport.styled(new Scene(root, 400, 600)));
        stage.show();
    }

    @Test
    void the_code_of_an_existing_story_is_a_link_that_opens_it() throws Exception {
        show("see US-7 and US-999");

        then(script("document.querySelectorAll('a.story-link').length")).isEqualTo(1);
        script("document.querySelector('a.story-link').click()");
        WaitForAsyncUtils.waitForFxEvents();

        then(opened).containsExactly("US-000007");
    }

    @Test
    void code_and_existing_links_are_left_alone() throws Exception {
        show("`US-7` [US-7](https://example.com) and #7");

        then(script("document.querySelectorAll('a.story-link').length")).isEqualTo(1);
        then(script("document.querySelector('a.story-link').textContent")).isEqualTo("#7");
    }

    private void show(final String text) throws Exception {
        controller.appendMessage(new ReplyMessage(text));
        // the message pane and its web view are added asynchronously: wait for the view before querying it
        WaitForAsyncUtils.waitFor(5, TimeUnit.SECONDS,
            () -> !lookup(".web-view").queryAll().isEmpty()
                && (Boolean) script("document.querySelector('a.story-link') != null"));
    }

    private Object script(final String script) {
        final Object[] result = new Object[1];
        interact(() -> result[0] = lookup(".web-view").queryAs(WebView.class).getEngine().executeScript(script));
        return result[0];
    }
}
