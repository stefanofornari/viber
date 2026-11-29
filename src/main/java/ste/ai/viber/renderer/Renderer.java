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

import ste.llm.chat.model.Chat;
import ste.llm.chat.model.ChatMessage;
import ste.llm.chat.model.Conversation;


/**
 * Renders the content of a Conversation, Chat, or ChatMessage.
 */
public interface Renderer {

    /**
     * Renders the given conversation.
     *
     * @param conversation the conversation to render
     * @throws IllegalArgumentException if conversation is null
     */
    void render(Conversation conversation);

    /**
     * Renders the given chat.
     *
     * @param chat the chat to render
     * @throws IllegalArgumentException if chat is null
     */
    void render(Chat chat);

    /**
     * Renders the given message.
     *
     * @param message the message to render
     * @throws IllegalArgumentException if message is null
     */
    void render(ChatMessage message);
}
