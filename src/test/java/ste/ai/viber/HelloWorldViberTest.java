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

import org.junit.jupiter.api.Test;


import static com.github.stefanbirkner.systemlambda.SystemLambda.tapSystemOut;
import static com.github.stefanbirkner.systemlambda.SystemLambda.withTextFromSystemIn;
import static org.assertj.core.api.BDDAssertions.then;
import ste.xtest.llm.DummyStreamingChatModel;

@org.junit.jupiter.api.extension.ExtendWith(ste.ai.viber.cli.TestNameLogger.class)
class HelloWorldViberTest {

    @Test
    void starts_session_and_renders_hello_world_conversation() throws Exception {
        String name = "Alice";

        DummyStreamingChatModel dummyModel = new DummyStreamingChatModel();
        dummyModel.toolChoice = dev.langchain4j.model.chat.request.ToolChoice.AUTO;

        String[] output = new String[1];
        withTextFromSystemIn(name)
            .execute(() -> {
                output[0] = tapSystemOut(() -> {
                    Viber viber = new HelloWorldViber(dummyModel);
                    viber.start();
                });
            });

        String actual = output[0];
        String expected = "What's your name?\n" +
            "--- System ---\n" +
            "  use mock 'hello world.2.txt'\n" +
            "To greet the user, use the InputTool with the prompt 'What is your name?'. execute tool input with arguments: What's your name?\n" +
            "--- Chat 1 ---\n" +
            "  VIBER/PROMPT> greet me by my name\n" +
            "  ACTOR/TOOL_EXECUTION_REQUEST[TOOL] {\"arguments\":{\"prompt\":\"What's your name?\"},\"tool\":\"input\"}\n" +
            "  VIBER/TOOL_EXECUTION_RESPONSE[OUT] " + name + "\n" +
            "  ACTOR/REPLY: Hello " + name + "!\n" +
            "\n";

        then(actual).isEqualToIgnoringNewLines(expected);
    }
}
