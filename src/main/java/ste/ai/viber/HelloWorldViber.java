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

package ste.ai.viber;

import ste.ai.viber.actor.LangChain4jActor;
import dev.langchain4j.model.chat.StreamingChatModel;
import java.util.List;
import ste.ai.viber.renderer.StringRenderer;
import ste.llm.chat.model.Chat;
import ste.llm.chat.model.Conversation;
import ste.llm.chat.model.PromptMessage;
import ste.llm.tools.InputTool;


public class HelloWorldViber implements Viber {
    private final StreamingChatModel chatModel;

    public HelloWorldViber(StreamingChatModel chatModel) {
        this.chatModel = chatModel;
    }

    @Override
    public void start() {
        LangChain4jActor actor = new LangChain4jActor(
            chatModel,
            List.<ste.llm.tools.Tool>of(new InputTool()),
            "use mock 'hello world.2.txt'\n" +
            "To greet the user, use the InputTool with the prompt 'What is your name?'. execute tool input with arguments: What's your name?"
        );

        Chat chat = new Chat(new PromptMessage("greet me by my name"));
        actor.chat(chat, msg -> {});

        Conversation conversation = actor.conversation();
        StringRenderer renderer = new StringRenderer();
        renderer.render(conversation);
    }
}
