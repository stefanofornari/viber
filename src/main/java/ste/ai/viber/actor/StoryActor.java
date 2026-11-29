package ste.ai.viber.actor;

import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.service.TokenStream;
import ste.llm.tools.FileSystemTools;
import ste.uzzo.agent.UzzoAgentBuilder;
import ste.uzzo.agent.story.UzzoStoryAgent;
import ste.uzzo.agent.tools.AskTools;
import ste.ai.viber.tools.ViberGUIAskTools;
import ste.llm.chat.model.Chat;
import ste.llm.chat.model.ChatMessage;
import ste.llm.chat.model.ToolExecutionMessage;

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
        super();
        requireNonNull(chatModel, "chatModel");
        requireNonNull(askTools, "askTools");
        requireNonNull(fileSystemTools, "fileSystemTools");

        this.askTools = askTools;
        this.fileSystemTools = fileSystemTools;

        agent = UzzoAgentBuilder.StoryAgentBuilder()
            .streamingChatModel(chatModel)
            .chatMemory(MessageWindowChatMemory.withMaxMessages(Integer.MAX_VALUE))
            .tools(askTools, fileSystemTools)
            .build();
    }

    @Override
    protected void onChatCancelled(Chat chat) {
        System.out.println("[CANCEL] StoryActor.onChatCancelled called for chat=" + chat);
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
            return new FileSystemTools(System.getProperty("user.dir"));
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