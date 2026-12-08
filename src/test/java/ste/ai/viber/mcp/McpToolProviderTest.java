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

package ste.ai.viber.mcp;

import static org.assertj.core.api.BDDAssertions.then;
import static ste.uzzo.agent.tools.AskTools.ASK_CONFIRMATION;
import static ste.uzzo.agent.tools.AskTools.ASK_MULTIPLE_CHOICE;
import static ste.uzzo.agent.tools.AskTools.ASK_QUESTION;
import static ste.uzzo.agent.tools.AskTools.ASK_SINGLE_CHOICE;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.service.tool.ToolExecutor;
import dev.langchain4j.service.tool.ToolProvider;
import dev.langchain4j.service.tool.ToolProviderRequest;
import dev.langchain4j.service.tool.ToolProviderResult;
import ste.uzzo.mcp.client.ServerUnavailableException;

class McpToolProviderTest {

    @Test
    void filters_server_tools_that_conflict_with_ask_tools_or_agent_skills() {
        ToolProvider serverTools = serverTools(
            ASK_QUESTION,
            ASK_SINGLE_CHOICE,
            ASK_MULTIPLE_CHOICE,
            ASK_CONFIRMATION,
            "activate_skill",
            "search_project"
        );
        McpToolProvider provider = new McpToolProvider(serverTools);

        List<String> names = provider.provideTools(new ToolProviderRequest(null, UserMessage.from("search")))
            .aiServiceTools()
            .stream()
            .map(tool -> tool.name())
            .toList();

        then(names).containsExactly("search_project");
    }

    @Test
    void preserves_the_delegate_dynamic_provider_flag() {
        ToolProvider dynamicProvider = new ToolProvider() {
            @Override
            public ToolProviderResult provideTools(ToolProviderRequest request) {
                return ToolProviderResult.builder().build();
            }

            @Override
            public boolean isDynamic() {
                return true;
            }
        };

        then(new McpToolProvider(dynamicProvider).isDynamic()).isTrue();
    }

    @Test
    void reports_server_unavailable_when_tools_cannot_be_listed() {
        ServerUnavailableException unavailable = new ServerUnavailableException("server stopped");
        AtomicReference<Throwable> reported = new AtomicReference<>();
        McpToolProvider provider = new McpToolProvider(request -> {
            throw unavailable;
        }, reported::set);

        Throwable failure = null;
        try {
            provider.provideTools(new ToolProviderRequest(null, UserMessage.from("search")));
        } catch (RuntimeException e) {
            failure = e;
        }

        then(failure).isSameAs(unavailable);
        then(reported.get()).isSameAs(unavailable);
    }

    @Test
    void reports_server_unavailable_during_tool_execution() {
        ServerUnavailableException unavailable = new ServerUnavailableException("server stopped");
        AtomicReference<Throwable> reported = new AtomicReference<>();
        ToolProvider serverTools = request -> ToolProviderResult.builder()
            .add(
                ToolSpecification.builder().name("search_project").description("Search project files").build(),
                (toolRequest, memoryId) -> {
                    throw unavailable;
                }
            )
            .build();
        McpToolProvider provider = new McpToolProvider(serverTools, reported::set);
        var tool = provider.provideTools(new ToolProviderRequest(null, UserMessage.from("search")))
            .aiServiceTools()
            .getFirst();
        ToolExecutionRequest request = ToolExecutionRequest.builder()
            .id("tool-call-1")
            .name("search_project")
            .arguments("{}")
            .build();

        Throwable failure = null;
        try {
            tool.toolExecutor().execute(request, null);
        } catch (RuntimeException e) {
            failure = e;
        }

        then(failure).isSameAs(unavailable);
        then(reported.get()).isSameAs(unavailable);
    }

    @Test
    void does_not_report_ordinary_tool_errors_as_server_loss() {
        RuntimeException toolError = new IllegalArgumentException("invalid arguments");
        AtomicReference<Throwable> reported = new AtomicReference<>();
        ToolProvider serverTools = request -> ToolProviderResult.builder()
            .add(
                ToolSpecification.builder().name("search_project").description("Search project files").build(),
                (toolRequest, memoryId) -> {
                    throw toolError;
                }
            )
            .build();
        McpToolProvider provider = new McpToolProvider(serverTools, reported::set);
        var tool = provider.provideTools(new ToolProviderRequest(null, UserMessage.from("search")))
            .aiServiceTools()
            .getFirst();
        ToolExecutionRequest request = ToolExecutionRequest.builder()
            .id("tool-call-1")
            .name("search_project")
            .arguments("{}")
            .build();

        Throwable failure = null;
        try {
            tool.toolExecutor().execute(request, null);
        } catch (RuntimeException e) {
            failure = e;
        }

        then(failure).isSameAs(toolError);
        then(reported.get()).isNull();
    }

    private ToolProvider serverTools(String... names) {
        return request -> {
            ToolProviderResult.Builder result = ToolProviderResult.builder();
            ToolExecutor executor = (toolRequest, memoryId) -> "ok";
            for (String name : names) {
                result.add(ToolSpecification.builder().name(name).description(name).build(), executor);
            }
            return result.build();
        };
    }
}
