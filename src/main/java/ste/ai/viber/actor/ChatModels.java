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

import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;

/**
 * Creates the streaming chat models used by the actors.
 */
public final class ChatModels {

    private ChatModels() {
    }

    /**
     * Creates an OpenAI-compatible streaming chat model.
     *
     * @param endpoint the base URL of the LLM provider
     * @param apiKey the API key
     * @param model the model name
     * @return the streaming chat model
     */
    public static StreamingChatModel openAi(String endpoint, String apiKey, String model) {
        return OpenAiStreamingChatModel.builder()
            .baseUrl(endpoint)
            .apiKey(apiKey)
            .modelName(model)
            .returnThinking(true)
            .logRequests(true)
            .logResponses(true)
            .build();
    }
}
