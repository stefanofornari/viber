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

package ste.ai.viber.cli;

import dev.langchain4j.exception.AuthenticationException;
import dev.langchain4j.exception.RateLimitException;
import org.junit.jupiter.api.Test;

import java.io.StringReader;

import ste.ai.viber.actor.Actor;

import static org.assertj.core.api.BDDAssertions.then;
import ste.llm.chat.model.Chat;
import ste.llm.chat.model.ChatMessage;
import ste.llm.chat.model.Conversation;
import ste.llm.chat.model.ErrorMessage;
import ste.llm.chat.model.PromptMessage;
import ste.llm.chat.model.ReplyMessage;

@org.junit.jupiter.api.extension.ExtendWith(TestNameLogger.class)
class ViberCLITest {

    @Test
    void chat_authentication_exception_is_wrapped_with_user_friendly_message() {
        Actor actor = new Actor() {
            @Override
            public void chat(Chat chat, java.util.function.Consumer<ChatMessage> onMessage) {
                throw new RuntimeException("Streaming chat failed", new AuthenticationException("PAID_MODEL_AUTH_REQUIRED: You need to sign in to use this model."));
            }

            @Override
            public Conversation conversation() {
                return new Conversation();
            }
        };

        Conversation conversation = new Conversation();
        ViberCLI cli = new ViberCLI(actor, conversation, new ste.ai.viber.renderer.StringRenderer(), new StringReader("hello\n"));
        cli.start();

        then(conversation.chats()).hasSize(1);
        Chat chat = conversation.chats().get(0);
        then(chat.messages()).hasSize(3);
        then(chat.messages().get(0)).isInstanceOf(PromptMessage.class);
        ErrorMessage errorMessage = (ErrorMessage) chat.messages().get(1);
        then(errorMessage.content()).contains("Authentication failed");
        then(errorMessage.content()).contains("PAID_MODEL_AUTH_REQUIRED");
        then(errorMessage.cause()).isInstanceOf(AuthenticationException.class);
        then(chat.messages().get(2)).isInstanceOf(ReplyMessage.class);
    }

    @Test
    void chat_rate_limit_exception_is_wrapped_with_user_friendly_message() {
        Actor actor = new Actor() {
            @Override
            public void chat(Chat chat, java.util.function.Consumer<ChatMessage> onMessage) {
                throw new RuntimeException("Streaming chat failed", new RateLimitException("Rate limit exceeded"));
            }

            @Override
            public Conversation conversation() {
                return new Conversation();
            }
        };

        Conversation conversation = new Conversation();
        ViberCLI cli = new ViberCLI(actor, conversation, new ste.ai.viber.renderer.StringRenderer(), new StringReader("hello\n"));
        cli.start();

        then(conversation.chats()).hasSize(1);
        Chat chat = conversation.chats().get(0);
        then(chat.messages()).hasSize(3);
        then(chat.messages().get(0)).isInstanceOf(PromptMessage.class);
        ErrorMessage errorMessage = (ErrorMessage) chat.messages().get(1);
        then(errorMessage.content()).contains("Rate limit exceeded");
        then(errorMessage.cause()).isInstanceOf(RateLimitException.class);
        then(chat.messages().get(2)).isInstanceOf(ReplyMessage.class);
    }
}
