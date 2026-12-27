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

import dev.langchain4j.model.output.TokenUsage;
import ste.llm.chat.model.ChatTokenUsage;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.exception.ToolExecutionException;
import dev.langchain4j.exception.UnsupportedFeatureException;
import dev.langchain4j.model.chat.response.StreamingHandle;
import org.json.JSONObject;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CancellationException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.Set;
import ste.lazyjava.safe.Safe;
import ste.llm.chat.model.Chat;
import ste.llm.chat.model.ChatMessage;
import ste.llm.chat.model.Conversation;
import ste.llm.chat.model.ErrorMessage;
import ste.llm.chat.model.PromptMessage;
import ste.llm.chat.model.ReplyMessage;
import ste.llm.chat.model.ThoughtMessage;
import ste.llm.chat.model.ToolExecutionMessage;
import ste.llm.chat.model.ToolInvocationMessage;
import ste.llm.tools.InvocationJSONObject;


public abstract class AgentActorBase implements CancellableActor, Safe {

    private static final Logger LOG = Logger.getLogger(AgentActorBase.class.getName());

    protected final Conversation conversation;
    private final ConcurrentMap<Chat, Set<ActiveStream>> activeStreams = new ConcurrentHashMap<>();
    private final ConcurrentMap<Chat, Consumer<ChatMessage>> messageCallbacks = new ConcurrentHashMap<>();

    protected AgentActorBase() {
        this.conversation = new Conversation();
    }

    @Override
    public Conversation conversation() {
        return conversation;
    }

    @Override
    public void chat(Chat chat, Consumer<ChatMessage> onMessage) {
        requireNonNull(chat, "chat");
        requireNonNull(onMessage, "onMessage");

        final boolean firstInteractionWithChat = !conversation.chats().contains(chat);
        if (firstInteractionWithChat) {
            conversation.addChat(chat);
        }

        // Store the callback for this chat (used for cancellation messages)
        messageCallbacks.put(chat, onMessage);

        final ActiveStream activeStream = new ActiveStream();
        activeStream.setOnMessage(onMessage);
        activeStreams.compute(chat, (ignored, streams) -> {
            final Set<ActiveStream> active = streams == null ? ConcurrentHashMap.newKeySet() : streams;
            active.add(activeStream);
            return active;
        });

        try {
            PromptMessage prompt = Prompts.latest(chat);
            String userMessage = firstInteractionWithChat
                ? Prompts.withHistory(chat, prompt)
                : prompt.content();
            TokenStream tokenStream = createTokenStream(userMessage);
            handleTokenStream(tokenStream, chat, onMessage, activeStream);
        } finally {
            if (!activeStream.isCancelled()) {
                activeStreams.computeIfPresent(chat, (ignored, streams) -> {
                    streams.remove(activeStream);
                    return streams.isEmpty() ? null : streams;
                });
                messageCallbacks.remove(chat);
            }
        }
    }

    protected abstract TokenStream createTokenStream(String userMessage);

    /**
     * Called after an interaction has been cancelled, allowing subclasses to
     * release any user-facing tool interaction associated with the chat.
     *
     * @param chat the stopped chat
     */
    protected void onChatCancelled(Chat chat) {
    }

    @Override
    public boolean cancel(Chat chat) {
        requireNonNull(chat, "chat");
        final AtomicBoolean cancelled = new AtomicBoolean();
        activeStreams.computeIfPresent(chat, (ignored, streams) -> {
            streams.forEach(activeStream -> cancelled.compareAndSet(false, activeStream.cancel()));
            return streams;
        });
        if (cancelled.get()) {
            onChatCancelled(chat);
            
            // Clean up after cancellation message is rendered
            activeStreams.remove(chat);
            messageCallbacks.remove(chat);
        }
        return cancelled.get();
    }

/**
     * Renders a cancellation message for the given chat using the stored callback.
     * This should be called from {@link #onChatCancelled(Chat)} to ensure the message appears in the chat UI.
     *
     * @param chat the chat that was cancelled
     * @param message the message to render
     */
    protected void renderCancellationMessage(Chat chat, ChatMessage message) {
        // Add message to chat model
        chat.addMessage(message);
        
        // Try stored callback first (works during active chat)
        Consumer<ChatMessage> callback = messageCallbacks.get(chat);
        if (callback != null) {
            callback.accept(message);
            return;
        }
        
        // Fallback: try active stream callback
        activeStreams.computeIfPresent(chat, (ignored, streams) -> {
            streams.forEach(stream -> stream.renderMessage(message));
            return streams;
        });
    }

    /**
     * Records the usage of one LLM response on the chat: the chat usage becomes
     * the sum of the previous usage and this one, the context in use becomes
     * the input tokens of this response (each request carries the whole
     * history) and the model name is remembered.
     */
    private void recordTokenUsage(Chat chat, String modelName, TokenUsage usage) {
        safe(modelName, chat::modelName);
        final ChatTokenUsage previous = chat.tokenUsage();
        final Integer context = (usage.inputTokenCount() != null)
            ? usage.inputTokenCount()
            : (previous == null) ? null : previous.contextTokenCount();
        final TokenUsage total = TokenUsage.sum(previous, usage);
        chat.tokenUsage(new ChatTokenUsage(
            total.inputTokenCount(), total.outputTokenCount(), total.totalTokenCount(), context));
    }

    /**
     * LangChain4j reports on the complete response the sum of the usage of
     * all tool-loop steps: returns the part of the last step only.
     *
     * @param total the usage of the complete response
     * @param intermediate the usage of the intermediate steps already recorded, or null
     * @return the usage of the last step
     */
    TokenUsage lastStepUsage(TokenUsage total, TokenUsage intermediate) {
        if (intermediate == null) {
            return total;
        }
        return new TokenUsage(
            difference(total.inputTokenCount(), intermediate.inputTokenCount()),
            difference(total.outputTokenCount(), intermediate.outputTokenCount()),
            difference(total.totalTokenCount(), intermediate.totalTokenCount())
        );
    }

    private Integer difference(Integer total, Integer counted) {
        if (total == null) {
            return null;
        }
        return Math.max(0, total - ((counted == null) ? 0 : counted));
    }

    private void handleTokenStream(
        TokenStream tokenStream,
        Chat chat,
        Consumer<ChatMessage> onMessage,
        ActiveStream activeStream
    ) {
        AtomicReference<Throwable> error = new AtomicReference<>();
        AtomicBoolean partialReceived = new AtomicBoolean(false);
        StringBuilder replyBuffer = new StringBuilder();
        StringBuilder thinkingBuffer = new StringBuilder();
        AtomicReference<TokenUsage> intermediateUsage = new AtomicReference<>();

        activeStream.onCancel(() -> {
            appendBufferedReply(replyBuffer, chat, onMessage);
            appendBufferedThought(thinkingBuffer, chat, onMessage);
        });
        if (activeStream.isCancelled()) {
            return;
        }

        tokenStream
            .onPartialResponseWithContext((partial, context) -> {
                activeStream.streamingHandle(context.streamingHandle());
                activeStream.ifActive(() -> {
                    LOG.log(Level.FINEST, "onPartialResponse: {0}", partial.text());
                    partialReceived.set(true);
                    replyBuffer.append(partial.text());

                    int newlineIndex;
                    while ((newlineIndex = replyBuffer.indexOf("\n")) >= 0) {
                        String line = replyBuffer.substring(0, newlineIndex).trim();
                        if (!line.isEmpty()) {
                            appendMessage(new ReplyMessage(line), chat, onMessage);
                        }
                        replyBuffer.delete(0, newlineIndex + 1);
                    }
                });
            })
            .onPartialThinkingWithContext((thinking, context) -> {
                activeStream.streamingHandle(context.streamingHandle());
                activeStream.ifActive(() -> {
                    LOG.log(Level.FINEST, "onPartialThinking: {0}", thinking.text());
                    thinkingBuffer.append(thinking.text());

                    int newlineIndex;
                    while ((newlineIndex = thinkingBuffer.indexOf("\n")) >= 0) {
                        String line = thinkingBuffer.substring(0, newlineIndex).trim();
                        if (!line.isEmpty()) {
                            appendMessage(new ThoughtMessage(line), chat, onMessage);
                        }
                        thinkingBuffer.delete(0, newlineIndex + 1);
                    }
                });
            })
            .onPartialToolCallWithContext((partialToolCall, context) -> {
                activeStream.streamingHandle(context.streamingHandle());
            })
            .onIntermediateResponse(response -> {
                // each tool-loop step reports its own usage: count it now, the final response sums all steps
                safe(response.metadata().tokenUsage(), usage -> {
                    intermediateUsage.accumulateAndGet(usage, TokenUsage::sum);
                    recordTokenUsage(chat, response.metadata().modelName(), usage);
                });
                activeStream.ifActive(() -> {
                    LOG.log(Level.FINEST, "onIntermediateResponse: hasToolExecutionRequests={0}", response.aiMessage().hasToolExecutionRequests());
                    if (response.aiMessage().hasToolExecutionRequests()) {
                        for (ToolExecutionRequest request : response.aiMessage().toolExecutionRequests()) {
                            ToolInvocationMessage toolMsg = new ToolInvocationMessage(
                                new InvocationJSONObject(request.name(), new JSONObject(request.arguments())));
                            appendMessage(toolMsg, chat, onMessage);
                        }
                    }
                });
                activeStream.throwIfCancelled();
            })
            .beforeToolExecution(execution -> {
                activeStream.throwIfCancelled();
            })
            .onToolExecuted(execution -> {
                activeStream.ifActive(() -> {
                    LOG.log(Level.FINEST, "onToolExecuted: name={0}, result={1}", new Object[]{execution.request().name(), execution.result()});
                    
                    // Check if this is an AskTools cancellation (user stopped the chat)
                    if (isAskToolsCancellation(execution)) {
                        // Don't add error message for user-initiated cancellation
                        return;
                    }
                    
                    String toolResult = execution.result();
                    if (execution.hasFailed()) {
                        appendMessage(new ErrorMessage(toolResult, null), chat, onMessage);
                    } else {
                        appendMessage(new ToolExecutionMessage(toolResult), chat, onMessage);
                    }
                });
                activeStream.throwIfCancelled();
            })
            .onCompleteResponse(response -> {
                activeStream.finish(() -> {
                    LOG.log(Level.FINEST, "onCompleteResponse: tokenUsage={0}", response.metadata().tokenUsage());
                    appendBufferedThought(thinkingBuffer, chat, onMessage);

                    if (!partialReceived.get()) {
                        safe(response.aiMessage().text(), finalReply -> {
                            if (!finalReply.isBlank()) {
                                appendMessage(new ReplyMessage(finalReply), chat, onMessage);
                            }
                        });
                    } else {
                        appendBufferedReply(replyBuffer, chat, onMessage);
                    }

                    safe(response.metadata().tokenUsage(), usage ->
                        recordTokenUsage(chat, response.metadata().modelName(), lastStepUsage(usage, intermediateUsage.get())));
                });
            })
            .onError(err -> {
                activeStream.finish(() -> {
                    LOG.log(Level.FINEST, "onError: {0}", err.getMessage());
                    error.set(err);
                    if (causedByToolExecutionException(err)) {
                        appendMessage(new ErrorMessage(err.getMessage(), err), chat, onMessage);
                    }
                });
            });

        try {
            if (!activeStream.isCancelled()) {
                tokenStream.start();
            }
            activeStream.await();
        } catch (CancellationException e) {
            if (!activeStream.isCancelled()) {
                throw e;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while streaming chat", e);
        }

        ifNotNull(error.get(), () -> {
            throw new RuntimeException("Streaming chat failed", error.get());
        });
    }

    private void appendBufferedReply(StringBuilder buffer, Chat chat, Consumer<ChatMessage> onMessage) {
        String remaining = buffer.toString().trim();
        if (!remaining.isEmpty()) {
            appendMessage(new ReplyMessage(remaining), chat, onMessage);
        }
        buffer.setLength(0);
    }

    private void appendBufferedThought(StringBuilder buffer, Chat chat, Consumer<ChatMessage> onMessage) {
        String remaining = buffer.toString().trim();
        if (!remaining.isEmpty()) {
            appendMessage(new ThoughtMessage(remaining), chat, onMessage);
        }
        buffer.setLength(0);
    }

    private void appendMessage(ChatMessage message, Chat chat, Consumer<ChatMessage> onMessage) {
        chat.addMessage(message);
        onMessage.accept(message);
    }

    private static boolean causedByToolExecutionException(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof ToolExecutionException) {
                return true;
            }
        }
        return false;
    }

    private static boolean isAskToolsCancellation(Object execution) {
        try {
            java.lang.reflect.Method hasFailedMethod = execution.getClass().getMethod("hasFailed");
            Boolean hasFailed = (Boolean) hasFailedMethod.invoke(execution);
            if (hasFailed == null || !hasFailed) {
                return false;
            }
            java.lang.reflect.Method errorMethod = execution.getClass().getMethod("error");
            Throwable cause = (Throwable) errorMethod.invoke(execution);
            if (cause == null) {
                return false;
            }
            for (Throwable c = cause; c != null; c = c.getCause()) {
                if (c instanceof ste.ai.viber.tools.ViberGUIAskTools.AskToolsCancelledException) {
                    return true;
                }
            }
        } catch (Exception e) {
            // If reflection fails, assume it's not a cancellation
        }
        return false;
    }

    private static final class ActiveStream {
        private final CountDownLatch finished = new CountDownLatch(1);
        private boolean cancelled;
        private boolean complete;
        private StreamingHandle streamingHandle;
        private Runnable onCancel = () -> {};
        private Consumer<ChatMessage> onMessage;

        synchronized boolean isCancelled() {
            return cancelled;
        }

        synchronized void ifActive(Runnable action) {
            if (!cancelled && !complete) {
                action.run();
            }
        }

        synchronized void onCancel(Runnable action) {
            onCancel = action;
            if (cancelled) {
                action.run();
            }
        }

        void setOnMessage(Consumer<ChatMessage> onMessage) {
            this.onMessage = onMessage;
        }

        void renderMessage(ChatMessage message) {
            if (onMessage != null) {
                onMessage.accept(message);
            }
        }

        void streamingHandle(StreamingHandle handle) {
            boolean cancelHandle;
            synchronized (this) {
                cancelHandle = cancelled;
                if (!cancelHandle && !complete) {
                    streamingHandle = handle;
                }
            }
            if (cancelHandle) {
                cancelStreamingHandle(handle);
            }
        }

        synchronized void finish(Runnable action) {
            if (cancelled || complete) {
                return;
            }
            try {
                action.run();
            } finally {
                complete = true;
                finished.countDown();
            }
        }

        boolean cancel() {
            final StreamingHandle handle;
            synchronized (this) {
                if (cancelled || complete) {
                    return false;
                }
                cancelled = true;
                onCancel.run();
                handle = streamingHandle;
                streamingHandle = null;
                finished.countDown();
            }
            if (handle != null) {
                cancelStreamingHandle(handle);
            }
            return true;
        }

        void throwIfCancelled() {
            if (isCancelled()) {
                throw new CancellationException("Chat interaction was cancelled");
            }
        }

        void await() throws InterruptedException {
            finished.await();
        }

        private static void cancelStreamingHandle(StreamingHandle handle) {
            try {
                handle.cancel();
            } catch (UnsupportedFeatureException e) {
                LOG.log(Level.WARNING, "The streaming model does not support cancellation", e);
            }
        }
    }
}
