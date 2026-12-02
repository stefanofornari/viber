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
import dev.langchain4j.service.TokenStream;
import ste.ai.viber.tools.ViberGUIAskTools;
import ste.llm.tools.FileSystemTools;
import ste.llm.chat.model.Chat;
import ste.llm.chat.model.ChatMessage;
import ste.llm.chat.model.ToolExecutionMessage;
import ste.uzzo.agent.UzzoAgentBuilder;
import ste.uzzo.agent.code.UzzoCodeAgent;
import ste.uzzo.agent.tools.AskTools;

/**
 * Viber actor that delegates coding requests to the Uzzo code agent.
 */
public class CodingActor extends AgentActorBase {

    private final UzzoCodeAgent agent;
    private final FileSystemTools fileSystemTools;
    private final AskTools askTools;

    /**
     * Creates a coding actor with file tools rooted at the current working directory.
     *
     * @param chatModel the streaming chat model used by the coding agent
     * @param askTools the tools used by the coding agent to interact with the user
     */
    public CodingActor(final StreamingChatModel chatModel, final AskTools askTools) {
        this(chatModel, askTools, defaultFileSystemTools());
    }

    /**
     * Creates a coding actor with the supplied file tools.
     *
     * @param chatModel the streaming chat model used by the coding agent
     * @param fileSystemTools the tools exposed to the coding agent
     * @param askTools the tools used by the coding agent to interact with the user
     */
    public CodingActor(final StreamingChatModel chatModel, final FileSystemTools fileSystemTools, final AskTools askTools) {
        this(chatModel, askTools, fileSystemTools);
    }

    /**
     * Creates a coding actor with the supplied user-interaction and file tools.
     *
     * @param chatModel the streaming chat model used by the coding agent
     * @param askTools the tools used by the coding agent to interact with the user
     * @param fileSystemTools the tools exposed to the coding agent
     */
    public CodingActor(final StreamingChatModel chatModel, final AskTools askTools, final FileSystemTools fileSystemTools) {
        super();
        requireNonNull(chatModel, "chatModel");
        requireNonNull(askTools, "askTools");
        requireNonNull(fileSystemTools, "fileSystemTools");

        this.askTools = askTools;
        this.fileSystemTools = fileSystemTools;

        agent = UzzoAgentBuilder.CodeAgentBuilder()
            .streamingChatModel(chatModel)
            .chatMemory(MessageWindowChatMemory.withMaxMessages(Integer.MAX_VALUE))
            .tools(askTools, fileSystemTools)
            .build();
    }

    @Override
    protected void onChatCancelled(Chat chat) {
        if (askTools instanceof ViberGUIAskTools guiAskTools) {
            guiAskTools.cancelPendingQuestions();
        }
        conversation.addChat(chat);
        renderCancellationMessage(chat, new ToolExecutionMessage("- INTERRUPTED BY THE USER -"));
    }

    /**
     * Returns the file tools configured for the coding agent.
     *
     * @return the configured file tools
     */
    public FileSystemTools fileSystemTools() {
        return fileSystemTools;
    }

    /**
     * Creates file tools rooted at the current working directory.
     *
     * @return file tools for the current working directory
     */
    private static FileSystemTools defaultFileSystemTools() {
        try {
            return new FileSystemTools(System.getProperty("user.dir"));
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize FileSystemTools", e);
        }
    }

    /**
     * Delegates a user message to the Uzzo code agent.
     *
     * @param userMessage the message from the user
     * @return the code agent's response stream
     */
    @Override
    protected TokenStream createTokenStream(String userMessage) {
        return agent.implement(userMessage);
    }
}
