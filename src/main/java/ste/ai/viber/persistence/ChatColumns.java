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
package ste.ai.viber.persistence;

import java.util.List;
import ste.llm.chat.model.Chat;

/**
 * The chats shown on the canvas, as seen by {@link ChatPersistence}.
 */
public interface ChatColumns {

    /**
     * A chat shown on the canvas.
     *
     * @param chat the chat
     * @param collapsed true if the user collapsed it
     */
    record ChatState(Chat chat, boolean collapsed) {
    }

    /**
     * Returns the chats in canvas order; columns with no chat yet are not listed.
     *
     * @return the chats and their state
     */
    List<ChatState> chatStates();

    /**
     * Registers a listener called when chats are added or removed, reordered
     * or collapsed or expanded.
     *
     * @param listener the listener
     */
    void onChange(Runnable listener);
}
