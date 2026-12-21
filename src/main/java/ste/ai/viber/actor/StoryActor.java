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
import dev.langchain4j.service.tool.ToolProvider;
import java.nio.file.Paths;
import ste.llm.tools.fs.FileSystemTools;
import ste.uzzo.agent.UzzoAgentBuilder;
import ste.uzzo.agent.story.UzzoStoryAgent;
import ste.uzzo.agent.tools.AskTools;
import ste.ai.viber.tools.ViberGUIAskTools;
import ste.llm.chat.model.Chat;
import ste.llm.chat.model.ChatMessage;

public class StoryActor extends AgentActorBase {

    private final UzzoStoryAgent agent;
    private final FileSystemTools fileSystemTools;
    private final AskTools askTools;

    public StoryActor(final StreamingChatModel chatModel, final AskTools askTools) {
        this(chatModel, askTools, defaultFileSystemTools());
    }

    public StoryActor(final StreamingChatModel chatModel, final FileSystemTools fileSystemTools, final AskTools askTools) {
        this(chatModel, askTools, fileSystemTools);
    }

    public StoryActor(final StreamingChatModel chatModel, final AskTools askTools, final FileSystemTools fileSystemTools) {
        this(chatModel, askTools, fileSystemTools, null);
    }

    public StoryActor(
        final StreamingChatModel chatModel,
        final AskTools askTools,
        final FileSystemTools fileSystemTools,
        final ToolProvider mcpToolProvider
    ) {
        super();
        requireNonNull(chatModel, "chatModel");
        requireNonNull(askTools, "askTools");
        if (fileSystemTools == null && mcpToolProvider == null) {
            requireNonNull(fileSystemTools, "fileSystemTools");
        }

        this.askTools = askTools;
        this.fileSystemTools = fileSystemTools;

        var builder = UzzoAgentBuilder.StoryAgentBuilder()
            .streamingChatModel(chatModel)
            .chatMemory(MessageWindowChatMemory.withMaxMessages(Integer.MAX_VALUE));
        if (fileSystemTools != null) {
            builder.tools(askTools, fileSystemTools);
        } else {
            builder.tools(askTools);
        }
        if (mcpToolProvider != null) {
            builder.toolProviders(mcpToolProvider);
        }
        agent = builder.build();
    }

    @Override
    protected void onChatCancelled(Chat chat) {
        if (askTools instanceof ViberGUIAskTools guiAskTools) {
            guiAskTools.cancelPendingQuestions();
        }
        // Send interruption message to chat and render it
        conversation.addChat(chat);
        ChatMessage msg = new ste.llm.chat.model.ToolExecutionMessage("- INTERRUPTED BY THE USER -");
        renderCancellationMessage(chat, msg);
    }

    public FileSystemTools fileSystemTools() {
        return fileSystemTools;
    }

    private static FileSystemTools defaultFileSystemTools() {
        try {
            return new FileSystemTools(Paths.get(System.getProperty("user.dir")));
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize FileSystemTools", e);
        }
    }

    @Override
    protected TokenStream createTokenStream(String userMessage) {
        return agent.stories(userMessage);
    }
}
