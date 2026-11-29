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

package ste.ai.viber.actor;

import java.util.function.Consumer;
import ste.llm.chat.model.Chat;
import ste.llm.chat.model.ChatMessage;
import ste.llm.chat.model.Conversation;
import ste.llm.chat.model.PromptMessage;
import ste.llm.chat.model.ReplyMessage;

public class StdInStdOutActor implements Actor {
    private final Conversation conversation;

    public StdInStdOutActor() {
        this.conversation = new Conversation();
    }

    @Override
    public void chat(Chat chat, Consumer<ChatMessage> onMessage) {
        PromptMessage prompt = Prompts.latest(chat);
        String reply = "Echo: " + prompt.content();
        ReplyMessage replyMessage = new ReplyMessage(reply);
        chat.addMessage(replyMessage);
        onMessage.accept(replyMessage);
    }

    @Override
    public Conversation conversation() {
        return conversation;
    }
}
