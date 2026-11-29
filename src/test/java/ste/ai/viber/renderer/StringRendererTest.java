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


import static com.github.stefanbirkner.systemlambda.SystemLambda.tapSystemOut;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenThrownBy;
import org.json.JSONObject;
import ste.llm.chat.model.Chat;
import ste.llm.chat.model.ChatMessage;
import ste.llm.chat.model.Conversation;
import ste.llm.chat.model.PromptMessage;
import ste.llm.chat.model.ReplyMessage;
import ste.llm.chat.model.SystemMessage;
import ste.llm.chat.model.ThoughtMessage;
import ste.llm.chat.model.ToolExecutionMessage;
import ste.llm.chat.model.ToolInvocationMessage;
import ste.llm.tools.InvocationJSONObject;

@org.junit.jupiter.api.extension.ExtendWith(ste.ai.viber.cli.TestNameLogger.class)
class StringRendererTest {

    @Test
    void renders_conversation_with_one_chat_containing_two_messages() throws Exception {
        Chat chat = new Chat(new PromptMessage("Hello"));
        chat.addMessage(new ReplyMessage("Hi there"));

        Conversation conversation = new Conversation().addChat(chat);
        String output = tapSystemOut(() -> new StringRenderer().render(conversation));

        then(output)
            .isEqualTo("--- Chat 1 ---\n" +
                "  VIBER/PROMPT> Hello\n" +
                "  ACTOR/REPLY: Hi there\n" +
                "\n");
    }

    @Test
    void renders_multiple_chats_separated() throws Exception {
        Chat chat1 = new Chat(new PromptMessage("Feature A?"));
        Chat chat2 = new Chat(new PromptMessage("Feature B?"));

        Conversation conversation = new Conversation()
            .addChat(chat1)
            .addChat(chat2);

        String output = tapSystemOut(() -> new StringRenderer().render(conversation));

        then(output)
            .isEqualTo("--- Chat 1 ---\n" +
                "  VIBER/PROMPT> Feature A?\n" +
                "\n" +
                "--- Chat 2 ---\n" +
                "  VIBER/PROMPT> Feature B?\n" +
                "\n");
    }

    @Test
    void renders_different_message_types_distinctly() throws Exception {
        Chat chat = new Chat(new PromptMessage("prompt text"));
        chat.addMessage(new ReplyMessage("reply text"));
        chat.addMessage(new ThoughtMessage("thought text"));

        Conversation conversation = new Conversation().addChat(chat);
        String output = tapSystemOut(() -> new StringRenderer().render(conversation));

        then(output)
            .isEqualTo("--- Chat 1 ---\n" +
                "  VIBER/PROMPT> prompt text\n" +
                "  ACTOR/REPLY: reply text\n" +
                "  ACTOR/THOUGHT~ thought text\n" +
                "\n");
    }

    @Test
    void renders_system_message_before_chats() throws Exception {
        Chat chat = new Chat(new PromptMessage("Hello"));

        Conversation conversation = new Conversation()
            .systemMessage(new SystemMessage("You are a helpful assistant"))
            .addChat(chat);

        String output = tapSystemOut(() -> new StringRenderer().render(conversation));

        then(output)
            .isEqualTo("--- System ---\n" +
                "  You are a helpful assistant\n" +
                "--- Chat 1 ---\n" +
                "  VIBER/PROMPT> Hello\n" +
                "\n");
    }

    @Test
    void renders_conversation_without_system_message() throws Exception {
        Chat chat = new Chat(new PromptMessage("Hello"));

        Conversation conversation = new Conversation().addChat(chat);
        String output = tapSystemOut(() -> new StringRenderer().render(conversation));

        then(output)
            .isEqualTo("--- Chat 1 ---\n" +
                "  VIBER/PROMPT> Hello\n" +
                "\n");
    }

    @Test
    void renders_empty_conversation_gracefully() throws Exception {
        Conversation conversation = new Conversation();
        String output = tapSystemOut(() -> new StringRenderer().render(conversation));

        then(output).isEqualTo("(empty conversation)\n");
    }

    @Test
    void renders_tool_messages_with_distinct_prefix() throws Exception {
        Chat chat = new Chat(new PromptMessage("Hello"));
        chat.addMessage(new ToolInvocationMessage(new InvocationJSONObject("search", new JSONObject("{\"query\":\"foo\"}"))));
        chat.addMessage(new ToolExecutionMessage("result: 3 items"));

        Conversation conversation = new Conversation().addChat(chat);
        String output = tapSystemOut(() -> new StringRenderer().render(conversation));

        then(output)
            .isEqualTo("--- Chat 1 ---\n" +
                 "  VIBER/PROMPT> Hello\n" +
                 "  ACTOR/TOOL_EXECUTION_REQUEST[TOOL] {\"arguments\":{\"query\":\"foo\"},\"tool\":\"search\"}\n" +
                 "  VIBER/TOOL_EXECUTION_RESPONSE[OUT] result: 3 items\n" +
                 "\n");
    }

    @Test
    void renders_single_chat_incrementally() throws Exception {
        Chat chat = new Chat(new PromptMessage("Hello"));

        String output = tapSystemOut(() -> new StringRenderer().render(chat));

        then(output)
            .isEqualTo("--- Chat 1 ---\n" +
                "  VIBER/PROMPT> Hello\n" +
                "\n");
    }

    @Test
    void renders_single_message_incrementally() throws Exception {
        ChatMessage message = new ReplyMessage("Hi there");
        String output = tapSystemOut(() -> new StringRenderer().render(message));

        then(output).isEqualTo("  ACTOR/REPLY: Hi there\n");
    }

    @Test
    void render_throws_on_null_conversation() throws Exception {
        StringRenderer renderer = new StringRenderer();
        thenThrownBy(() -> tapSystemOut(() -> renderer.render((Conversation) null)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("conversation must not be null");
    }

    @Test
    void renderChat_throws_on_null_chat() throws Exception {
        StringRenderer renderer = new StringRenderer();
        thenThrownBy(() -> tapSystemOut(() -> renderer.render((Chat) null)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("chat must not be null");
    }

    @Test
    void renderMessage_throws_on_null_message() throws Exception {
        StringRenderer renderer = new StringRenderer();
        thenThrownBy(() -> tapSystemOut(() -> renderer.render((ChatMessage) null)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("message must not be null");
    }
}
