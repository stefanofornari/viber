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

import java.util.List;
import java.util.concurrent.TimeUnit;
import javafx.application.HostServices;
import javafx.scene.Scene;
import javafx.scene.control.TitledPane;
import javafx.stage.Stage;
import static org.assertj.core.api.BDDAssertions.then;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;
import org.testfx.util.WaitForAsyncUtils;
import ste.ai.viber.cli.ViberApplication;
import ste.llm.chat.model.Chat;
import ste.llm.chat.model.PromptMessage;
import ste.llm.chat.model.ToolInvocationMessage;
import ste.llm.tools.InvocationJSONObject;

class ChatLoadingTest extends ApplicationTest {

    // enough to take several batches
    private static final int CALLS = 300;

    private GUIRenderer renderer;

    @Override
    public void start(Stage stage) throws Exception {
        ViberApplication.HOST = new HostServices();
        renderer = new GUIRenderer();
        stage.setScene(ste.ai.viber.test.FXTestSupport.styled(new Scene(renderer, 800, 600)));
        stage.show();
    }

    @Test
    void a_big_saved_chat_is_loaded_in_batches() throws Exception {
        final Chat chat = bigChat();

        interact(() -> {
            renderer.restoring(List.of(chat), List.of());
            renderer.render(conversationOf(chat));
        });
        WaitForAsyncUtils.waitFor(5, TimeUnit.SECONDS, () -> panes() > 0);

        then(renderer.selectedChatLoadingProperty().get()).isTrue();
        then(lookup("#chatLoading").queryAll()).hasSize(1);

        waitLoaded();

        then(panes()).isEqualTo(CALLS + 1);
        then(lookup("#chatLoading").queryAll()).isEmpty();
        then(renderer.messageExpanded(chat, chat.prompt())).contains(true);
        then(renderer.messageExpanded(chat, chat.messages().get(1))).contains(false);
    }

    @Test
    void a_collapsed_chat_is_loaded_when_expanded() throws Exception {
        final Chat chat = bigChat();

        interact(() -> {
            renderer.restoring(List.of(chat), List.of(chat));
            renderer.render(conversationOf(chat));
        });
        WaitForAsyncUtils.sleep(300, TimeUnit.MILLISECONDS);

        then(panes()).isZero();

        interact(() -> renderer.collapse(chat, false));
        waitLoaded();

        then(panes()).isEqualTo(CALLS + 1);
    }

    private Chat bigChat() {
        final Chat chat = new Chat(new PromptMessage("the prompt"));
        for (int i = 0; i < CALLS; i++) {
            chat.addMessage(new ToolInvocationMessage(
                new InvocationJSONObject("search", new JSONObject().put("query", "q" + i))));
        }
        return chat;
    }

    private ste.llm.chat.model.Conversation conversationOf(final Chat chat) {
        final ste.llm.chat.model.Conversation conversation = new ste.llm.chat.model.Conversation();
        conversation.addChat(chat);
        return conversation;
    }

    private long panes() {
        return lookup(".message").queryAll().stream().filter(TitledPane.class::isInstance).count();
    }

    private void waitLoaded() throws Exception {
        WaitForAsyncUtils.waitFor(60, TimeUnit.SECONDS,
            () -> panes() == CALLS + 1 && !renderer.selectedChatLoadingProperty().get());
    }
}
