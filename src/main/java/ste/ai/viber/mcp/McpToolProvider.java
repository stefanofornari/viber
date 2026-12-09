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

import static ste.uzzo.agent.tools.AskTools.ASK_CONFIRMATION;
import static ste.uzzo.agent.tools.AskTools.ASK_MULTIPLE_CHOICE;
import static ste.uzzo.agent.tools.AskTools.ASK_QUESTION;
import static ste.uzzo.agent.tools.AskTools.ASK_SINGLE_CHOICE;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Logger;

import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.invocation.InvocationContext;
import dev.langchain4j.service.tool.AiServiceTool;
import dev.langchain4j.service.tool.ToolExecutionResult;
import dev.langchain4j.service.tool.ToolExecutor;
import dev.langchain4j.service.tool.ToolProvider;
import dev.langchain4j.service.tool.ToolProviderRequest;
import dev.langchain4j.service.tool.ToolProviderResult;
import ste.uzzo.mcp.client.ServerUnavailableException;

/**
 * Filters conflicting MCP tool names and reports when the MCP server is unavailable.
 */
public final class McpToolProvider implements ToolProvider {

    private static final Logger LOG = Logger.getLogger(McpToolProvider.class.getName());
    private static final Set<String> RESERVED_NAMES = Set.of(
        ASK_QUESTION,
        ASK_SINGLE_CHOICE,
        ASK_MULTIPLE_CHOICE,
        ASK_CONFIRMATION,
        "activate_skill",
        "RegisterAgent"
    );

    private final ToolProvider delegate;
    private final Consumer<Throwable> serverLostHandler;
    private final AtomicBoolean serverLossReported = new AtomicBoolean();
    private final Set<String> reportedConflicts = ConcurrentHashMap.newKeySet();

    /**
     * Creates an MCP provider that omits tools conflicting with Viber's interactive and skill tools.
     *
     * @param delegate MCP server's tool provider
     */
    public McpToolProvider(ToolProvider delegate) {
        this(delegate, failure -> { });
    }

    /**
     * Creates an MCP provider that reports when the server becomes unavailable.
     *
     * @param delegate MCP server's tool provider
     * @param serverLostHandler called once when the server is reported unavailable
     */
    public McpToolProvider(ToolProvider delegate, Consumer<Throwable> serverLostHandler) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.serverLostHandler = Objects.requireNonNull(serverLostHandler, "serverLostHandler");
    }

    @Override
    public ToolProviderResult provideTools(ToolProviderRequest request) {
        final List<AiServiceTool> availableTools;
        try {
            availableTools = delegate.provideTools(request).aiServiceTools().stream()
                .filter(tool -> !isReserved(tool.name()))
                .map(this::observeServerAvailability)
                .toList();
        } catch (RuntimeException failure) {
            reportServerUnavailable(failure);
            throw failure;
        }
        return new ToolProviderResult(availableTools);
    }

    @Override
    public boolean isDynamic() {
        return delegate.isDynamic();
    }

    private boolean isReserved(String name) {
        if (!RESERVED_NAMES.contains(name)) {
            return false;
        }
        if (reportedConflicts.add(name)) {
            LOG.warning("Ignoring MCP tool '" + name + "' because it conflicts with a Viber tool");
        }
        return true;
    }

    private AiServiceTool observeServerAvailability(AiServiceTool tool) {
        ToolExecutor executor = tool.toolExecutor();
        ToolExecutor observedExecutor = new ToolExecutor() {
            @Override
            public String execute(ToolExecutionRequest request, Object memoryId) {
                return observeServerAvailability(() -> executor.execute(request, memoryId));
            }

            @Override
            public ToolExecutionResult executeWithContext(ToolExecutionRequest request, InvocationContext context) {
                return observeServerAvailability(() -> executor.executeWithContext(request, context));
            }
        };
        return AiServiceTool.builder()
            .toolSpecification(tool.toolSpecification())
            .toolExecutor(observedExecutor)
            .returnBehavior(tool.returnBehavior())
            .build();
    }

    private <T> T observeServerAvailability(Supplier<T> operation) {
        try {
            return operation.get();
        } catch (RuntimeException failure) {
            reportServerUnavailable(failure);
            throw failure;
        }
    }

    private void reportServerUnavailable(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof ServerUnavailableException) {
                if (serverLossReported.compareAndSet(false, true)) {
                    serverLostHandler.accept(cause);
                }
                return;
            }
            if (cause.getCause() == cause) {
                return;
            }
        }
    }
}
