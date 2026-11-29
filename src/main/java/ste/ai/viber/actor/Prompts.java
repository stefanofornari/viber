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

import ste.llm.chat.model.Chat;
import ste.llm.chat.model.ChatMessage;
import ste.llm.chat.model.PromptMessage;

/**
 * Helper to find the prompt an actor has to answer in a chat that may contain
 * more than one user prompt.
 */
final class Prompts {

    private Prompts() {
    }

    /**
     * Returns the most recent {@link PromptMessage} of the chat, or the chat's
     * first prompt if no prompt is found among its messages.
     */
    static PromptMessage latest(Chat chat) {
        PromptMessage latest = null;
        for (ChatMessage message : chat.messages()) {
            if (message instanceof PromptMessage prompt) {
                latest = prompt;
            }
        }
        return (latest != null) ? latest : chat.prompt();
    }
}
