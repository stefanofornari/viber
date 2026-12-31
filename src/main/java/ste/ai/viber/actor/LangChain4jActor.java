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

import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.tool.ToolProvider;
import ste.uzzo.agent.tools.AskTools;

import java.util.List;
import ste.lazyjava.annotation.NonBlank;
import ste.llm.chat.model.SystemMessage;
import ste.llm.tools.Tool;
import ste.ai.viber.tools.ViberGUIAskTools;

public class LangChain4jActor extends AgentActorBase {
    public interface ActorService {
        TokenStream chat(@UserMessage String userMessage);
    }

    private final ActorService service;

    public LangChain4jActor(
        StreamingChatModel streamingChatModel,
        List<Tool> tools,
        @NonBlank String systemPrompt
    ) {
        this(streamingChatModel, tools, systemPrompt, null, null);
    }

    /**
     * Creates an actor with fixed tools and an optional dynamic provider.
     *
     * @param streamingChatModel model used by the actor
     * @param tools fixed tools available to the actor
     * @param systemPrompt actor system prompt
     * @param toolProvider additional tool provider
     */
    public LangChain4jActor(
        StreamingChatModel streamingChatModel,
        List<Tool> tools,
        @NonBlank String systemPrompt,
        ToolProvider toolProvider
    ) {
        this(streamingChatModel, tools, systemPrompt, null, toolProvider);
    }

    /**
     * Creates an actor with fixed tools, interactive tools and an optional dynamic provider.
     *
     * @param streamingChatModel model used by the actor
     * @param tools fixed tools available to the actor
     * @param systemPrompt actor system prompt
     * @param askTools interactive tools available to the actor
     * @param toolProvider additional tool provider
     */
    public LangChain4jActor(
        StreamingChatModel streamingChatModel,
        List<Tool> tools,
        @NonBlank String systemPrompt,
        AskTools askTools,
        ToolProvider toolProvider
    ) {
        requireNonNull(streamingChatModel, "streamingChatModel");
        requireFullyNonNull(tools, "tools");

        conversation.systemMessage(new SystemMessage(systemPrompt));

        var builder = AiServices.builder(ActorService.class)
            .streamingChatModel(streamingChatModel)
            .chatMemory(MessageWindowChatMemory.withMaxMessages(Integer.MAX_VALUE))
            .tools(tools.toArray())
            .systemMessageProvider(o -> systemPrompt);
        if (askTools != null) {
            builder.tools(askTools);
        }
        if (toolProvider != null) {
            builder.toolProviders(toolProvider);
        }
        this.service = builder.build();
    }

    @Override
    protected TokenStream createTokenStream(String userMessage) {
        return service.chat(userMessage);
    }
}
