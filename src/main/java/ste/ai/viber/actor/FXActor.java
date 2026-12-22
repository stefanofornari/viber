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


import ste.ai.viber.renderer.Renderer;
import ste.ai.viber.tools.QuestionJSONObject;
import ste.llm.chat.model.ToolInvocationMessage;

import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import javafx.scene.Node;
import org.json.JSONObject;
import ste.lazyjava.safe.Safe;
import ste.llm.chat.model.Chat;
import ste.llm.chat.model.ChatMessage;
import ste.llm.chat.model.Conversation;
import ste.llm.chat.model.ErrorMessage;
import ste.llm.chat.model.ReplyMessage;
import ste.llm.chat.model.ThoughtMessage;
import ste.llm.chat.model.ToolExecutionMessage;
import ste.llm.tools.InvocationJSONObject;

/**
 * Actor implementation for dev-mode manual message creation.
 *
 * <p>This actor does not interact with an LLM. Instead, it provides methods
 * to manually add messages to the current chat, making it suitable for
 * interactive testing and development.</p>
 */
public class FXActor implements Actor, Safe {

    private Conversation conversation;
    private Renderer renderer;
    private Chat currentChat;
    private Consumer<Node> askToolConsumer;
    private Consumer<Chat> communicationEndHandler = chat -> {};

    public FXActor(Conversation conversation, Renderer renderer) {
        requireNonNull(conversation, "conversation");
        this.conversation = conversation;
        this.renderer = renderer;
    }

    public void renderer(Renderer renderer) {
        requireNonNull(renderer, "renderer");
        this.renderer = renderer;
    }

    /**
     * Sets the handler notified when the actor answers a chat with a reply or an
     * error, which ends the communication started by the user's prompt.
     *
     * @param handler receives the chat whose communication ended
     */
    public void communicationEndHandler(Consumer<Chat> handler) {
        requireNonNull(handler, "handler");
        this.communicationEndHandler = handler;
    }

    public void askToolConsumer(Consumer<Node> consumer) {
        this.askToolConsumer = consumer;
    }

    @Override
    public void chat(Chat chat, Consumer<ChatMessage> onMessage) {
        requireNonNull(chat, "chat");
        requireNonNull(onMessage, "onMessage");
        boolean known = conversation.chats().contains(chat);
        if (!known) {
            conversation.addChat(chat);
        }
        currentChat = chat;
        if (!known) {
            // a new chat: render it (with the rest of the conversation). A chat that
            // is already rendered is not rebuilt, so its tab does not flicker.
            renderer.render(conversation);
        }
    }

    /**
     * Renders a message that has already been added to the current chat, e.g. a
     * follow-up prompt, without rebuilding the whole conversation.
     *
     * @param message the message to render
     */
    public void render(final ChatMessage message) {
        requireNonNull(message, "message");
        renderTo(targetChat(), message);
    }

    // messages go to the chat selected in the UI, not to the last one created
    private Chat targetChat() {
        if (renderer instanceof ste.ai.viber.renderer.GUIRenderer gui && gui.selectedChat() != null) {
            currentChat = gui.selectedChat();
        }
        return currentChat;
    }

    private void renderTo(Chat chat, ChatMessage message) {
        if (renderer instanceof ste.ai.viber.renderer.GUIRenderer gui && chat != null) {
            gui.render(chat, message);
        } else {
            renderer.render(message);
        }
    }

    @Override
    public Conversation conversation() {
        return conversation;
    }

    public Chat currentChat() {
        return currentChat;
    }

    public void addReply(final String text) {
        addMessage(new ReplyMessage(text));
    }

    public void addThought(final String text) {
        addMessage(new ThoughtMessage(text));
    }

    public void addToolInvocation(final String text) {
        try {
            JSONObject json = new JSONObject(text);
            String toolName = json.getString("tool");
            JSONObject arguments = json.getJSONObject("arguments");
            
            // Check if it's an AskTools tool
            if (isAskToolsTool(toolName)) {
                addAskTool(toolName, arguments);
                return;
            }
            
            addMessage(new ToolInvocationMessage(new InvocationJSONObject(toolName, arguments)));
        } catch (Exception e) {
            addError("Invalid tool invocation JSON: " + e.getMessage());
        }
    }

    private boolean isAskToolsTool(String toolName) {
        return "AskQuestion".equals(toolName)
            || "AskSingleChoice".equals(toolName)
            || "AskMultipleChoice".equals(toolName)
            || "AskConfirmation".equals(toolName);
    }

    private void addAskTool(String toolName, JSONObject arguments) {
        if (askToolConsumer == null) {
            addError("AskTools not configured - no consumer available");
            return;
        }

        QuestionJSONObject askInv = new QuestionJSONObject(toolName, arguments);
        ToolInvocationMessage toolMsg = new ToolInvocationMessage(askInv);
        addMessage(toolMsg);

        // Render synchronously when on the JavaFX thread so the pane appears immediately
        // (dev-mode button press); otherwise delegate to the manager which schedules
        // the UI update on the FX thread (background tool execution).
        if (javafx.application.Platform.isFxApplicationThread()) {
            javafx.scene.Node pane = new ste.ai.viber.renderer.QuestionsPane();
            ((ste.ai.viber.renderer.QuestionsPane) pane).setToolName(toolName);
            askToolConsumer.accept(pane);
            ste.ai.viber.renderer.QuestionsPane.Question q =
                new ste.ai.viber.renderer.QuestionsPane.Question(toolMsg);
            q.answerFuture().thenAccept(answer -> addAskToolAnswer(toolName, answer));
            ((ste.ai.viber.renderer.QuestionsPane) pane).questions.add(q);
            return;
        }

        ste.ai.viber.renderer.QuestionsPaneManager manager =
            new ste.ai.viber.renderer.QuestionsPaneManager(askToolConsumer);

        CompletableFuture<?> answer = switch (toolName) {
            case "AskQuestion" -> manager.askQuestion(toolMsg);
            case "AskSingleChoice" -> manager.askSingleChoice(toolMsg);
            case "AskMultipleChoice" -> manager.askMultipleChoice(toolMsg);
            case "AskConfirmation" -> manager.askConfirmation(toolMsg);
            default -> throw new IllegalArgumentException("Unknown AskTools tool: " + toolName);
        };
        answer.thenAccept(result -> addAskToolAnswer(toolName, result));
    }

    private void addAskToolAnswer(String toolName, Object answer) {
        String result = "AskConfirmation".equals(toolName)
            ? Boolean.toString(answer instanceof Boolean confirmation
                ? confirmation
                : "Yes".equals(answer))
            : String.valueOf(answer);
        addToolReply(result);
    }

    public void addToolReply(final String text) {
        addMessage(new ToolExecutionMessage(text));
    }

    public void addError(final String text) {
        addMessage(new ErrorMessage(text, null));
    }

    private void addMessage(final ChatMessage message) {
        final Chat chat = targetChat();
        if (chat == null) {
            throw new IllegalStateException("No active chat");
        }
        chat.addMessage(message);
        renderTo(chat, message);
        if (message instanceof ReplyMessage || message instanceof ErrorMessage) {
            communicationEndHandler.accept(chat);
        }
    }
}
