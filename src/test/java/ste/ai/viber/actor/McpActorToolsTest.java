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

import static org.assertj.core.api.BDDAssertions.then;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.model.chat.request.ToolChoice;
import dev.langchain4j.service.tool.ToolExecutor;
import dev.langchain4j.service.tool.ToolProvider;
import dev.langchain4j.service.tool.ToolProviderResult;
import ste.ai.viber.mcp.McpToolProvider;
import ste.llm.chat.model.Chat;
import ste.llm.chat.model.ChatMessage;
import ste.llm.chat.model.ErrorMessage;
import ste.llm.chat.model.PromptMessage;
import ste.llm.chat.model.ToolExecutionMessage;
import ste.llm.chat.model.ToolInvocationMessage;
import ste.xtest.llm.DummyStreamingChatModel;

class McpActorToolsTest {

    @Test
    void langchain4j_actor_can_use_mcp_tools_with_ask_tools() {
        AtomicInteger invocations = new AtomicInteger();
        DummyStreamingChatModel model = modelRequiringTool();
        LangChain4jActor actor = new LangChain4jActor(
            model,
            List.of(),
            "system",
            new ScopeActorTest.DummyAskTools(),
            mcpTools(invocations)
        );

        runTool(actor);

        then(invocations).hasValue(1);
    }

    @Test
    void scope_actor_uses_mcp_tools_instead_of_filesystem_tools() {
        AtomicInteger invocations = new AtomicInteger();
        ScopeActor actor = new ScopeActor(modelRequiringTool(), new ScopeActorTest.DummyAskTools(), null, mcpTools(invocations));

        runTool(actor);

        then(actor.fileSystemTools()).isNull();
        then(invocations).hasValue(1);
    }

    @Test
    void story_actor_uses_mcp_tools_instead_of_filesystem_tools() {
        AtomicInteger invocations = new AtomicInteger();
        StoryActor actor = new StoryActor(modelRequiringTool(), new ScopeActorTest.DummyAskTools(), null, mcpTools(invocations));

        runTool(actor);

        then(actor.fileSystemTools()).isNull();
        then(invocations).hasValue(1);
    }

    @Test
    void coding_actor_uses_mcp_tools_instead_of_filesystem_tools() {
        AtomicInteger invocations = new AtomicInteger();
        CodingActor actor = new CodingActor(modelRequiringTool(), new ScopeActorTest.DummyAskTools(), null, mcpTools(invocations));

        runTool(actor);

        then(actor.fileSystemTools()).isNull();
        then(invocations).hasValue(1);
    }

    @Test
    void mcp_tool_call_and_result_are_emitted_as_regular_chat_messages() {
        AtomicInteger invocations = new AtomicInteger();
        LangChain4jActor actor = new LangChain4jActor(
            modelRequiringTool(),
            List.of(),
            "system",
            new ScopeActorTest.DummyAskTools(),
            mcpTools(invocations)
        );
        List<ChatMessage> emitted = new ArrayList<>();

        actor.chat(new Chat(new PromptMessage("execute tool search_project")), emitted::add);

        then(invocations).hasValue(1);
        then(emitted).anySatisfy(message -> then(message).isInstanceOf(ToolInvocationMessage.class));
        then(emitted).anySatisfy(message -> {
            then(message).isInstanceOf(ToolExecutionMessage.class);
            then(message.content()).isEqualTo("found");
        });
    }

    @Test
    void mcp_tool_failure_is_emitted_as_a_regular_error_message() {
        ToolProvider failingTools = new McpToolProvider(request -> ToolProviderResult.builder()
            .add(
                ToolSpecification.builder().name("search_project").description("Search the project").build(),
                (toolRequest, memoryId) -> {
                    throw new IllegalStateException("MCP tool failed");
                }
            )
            .build());
        LangChain4jActor actor = new LangChain4jActor(
            modelRequiringTool(),
            List.of(),
            "system",
            new ScopeActorTest.DummyAskTools(),
            failingTools
        );
        List<ChatMessage> emitted = new ArrayList<>();

        actor.chat(new Chat(new PromptMessage("execute tool search_project")), emitted::add);

        then(emitted).anySatisfy(message -> {
            then(message).isInstanceOf(ErrorMessage.class);
            then(message.content()).contains("MCP tool failed");
        });
        then(emitted).noneMatch(ToolExecutionMessage.class::isInstance);
    }

    private DummyStreamingChatModel modelRequiringTool() {
        DummyStreamingChatModel model = new DummyStreamingChatModel();
        model.toolChoice = ToolChoice.REQUIRED;
        return model;
    }

    private ToolProvider mcpTools(AtomicInteger invocations) {
        return new McpToolProvider(request -> {
            ToolExecutor executor = (toolRequest, memoryId) -> {
                invocations.incrementAndGet();
                return "found";
            };
            return ToolProviderResult.builder()
                .add(ToolSpecification.builder().name("search_project").description("Search the project").build(), executor)
                .build();
        });
    }

    private void runTool(Actor actor) {
        actor.chat(new Chat(new PromptMessage("execute tool search_project")), message -> {});
    }
}
