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

import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.exception.UnsupportedFeatureException;
import dev.langchain4j.model.ModelProvider;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.listener.ChatModelListener;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.request.ChatRequestParameters;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.chat.response.PartialResponse;
import dev.langchain4j.model.chat.response.PartialResponseContext;
import dev.langchain4j.model.chat.response.PartialThinking;
import dev.langchain4j.model.chat.response.PartialThinkingContext;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;
import dev.langchain4j.model.chat.response.StreamingHandle;
import dev.langchain4j.model.output.FinishReason;
import org.junit.jupiter.api.Test;
import ste.llm.chat.model.Chat;
import ste.llm.chat.model.ErrorMessage;
import ste.llm.chat.model.PromptMessage;
import ste.llm.chat.model.ReplyMessage;
import ste.llm.chat.model.ThoughtMessage;
import ste.llm.chat.model.ToolExecutionMessage;
import ste.llm.chat.model.ToolInvocationMessage;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.BDDAssertions.then;

class LangChain4jActorCancellationTest {

    @Test
    void stop_cancels_stream_releases_worker_and_keeps_partial_response() throws Exception {
        final PausedStreamingChatModel model = new PausedStreamingChatModel();
        final LangChain4jActor actor = new LangChain4jActor(model, List.of(), "system");
        final Chat chat = new Chat(new PromptMessage("question"));
        final AtomicReference<Throwable> failure = new AtomicReference<>();
        final Thread worker = new Thread(() -> {
            try {
                actor.chat(chat, ignored -> {});
            } catch (Throwable error) {
                failure.set(error);
            }
        });

        worker.start();
        then(model.partialReceived.await(5, TimeUnit.SECONDS)).isTrue();

        then(actor.cancel(chat)).isTrue();
        worker.join(5000);

        then(worker.isAlive()).isFalse();
        then(model.handle.cancelled()).isTrue();
        then(failure.get()).isNull();
        then(chat.messages()).anySatisfy(message -> {
            then(message).isInstanceOf(ReplyMessage.class);
            then(((ReplyMessage) message).content()).isEqualTo("partial response");
        });
    }

    @Test
    void stop_flushes_buffered_thought_and_reply_ignores_late_callbacks_and_adds_no_error() throws Exception {
        final AtomicReference<StreamingChatResponseHandler> handlerRef = new AtomicReference<>();
        final CountDownLatch partialReceived = new CountDownLatch(1);
        final TestStreamingHandle handle = new TestStreamingHandle();
        final StreamingChatModel model = new StreamingChatModel() {
            @Override
            public void chat(ChatRequest request, StreamingChatResponseHandler handler) {
                handlerRef.set(handler);
                handler.onPartialThinking(
                    new PartialThinking("thought line\ntrailing thought"),
                    new PartialThinkingContext(handle)
                );
                handler.onPartialResponse(
                    new PartialResponse("reply line\ntrailing reply"),
                    new PartialResponseContext(handle)
                );
                partialReceived.countDown();
            }
        };

        final LangChain4jActor actor = new LangChain4jActor(model, List.of(), "system");
        final Chat chat = new Chat(new PromptMessage("question"));
        final AtomicReference<Throwable> failure = new AtomicReference<>();
        final Thread worker = new Thread(() -> {
            try {
                actor.chat(chat, ignored -> {});
            } catch (Throwable error) {
                failure.set(error);
            }
        });

        worker.start();
        then(partialReceived.await(5, TimeUnit.SECONDS)).isTrue();
        then(actor.cancel(chat)).isTrue();
        worker.join(5000);

        then(worker.isAlive()).isFalse();
        then(failure.get()).isNull();

        // Late callbacks after cancellation must be ignored
        final StreamingChatResponseHandler handler = handlerRef.get();
        handler.onPartialResponse(new PartialResponse("late fragment"), new PartialResponseContext(handle));
        handler.onCompleteResponse(ChatResponse.builder().aiMessage(AiMessage.from("late final")).build());
        handler.onError(new RuntimeException("late error"));

        then(chat.messages()).filteredOn(ThoughtMessage.class::isInstance)
            .extracting(m -> ((ThoughtMessage) m).content())
            .containsExactly("thought line", "trailing thought");
        then(chat.messages()).filteredOn(ReplyMessage.class::isInstance)
            .extracting(m -> ((ReplyMessage) m).content())
            .containsExactly("reply line", "trailing reply");
        then(chat.messages()).noneMatch(ErrorMessage.class::isInstance);
    }

    @Test
    void stop_works_before_handle_is_available_and_when_handle_cancel_is_unsupported() throws Exception {
        final CountDownLatch startedWithoutHandle = new CountDownLatch(1);
        final AtomicReference<StreamingChatResponseHandler> noHandleHandler = new AtomicReference<>();
        final StreamingChatModel noHandleModel = new StreamingChatModel() {
            @Override
            public void chat(ChatRequest request, StreamingChatResponseHandler handler) {
                noHandleHandler.set(handler);
                startedWithoutHandle.countDown();
            }
        };

        final LangChain4jActor noHandleActor = new LangChain4jActor(noHandleModel, List.of(), "system");
        final Chat chat1 = new Chat(new PromptMessage("question"));
        final AtomicReference<Throwable> failure1 = new AtomicReference<>();
        final Thread worker1 = new Thread(() -> {
            try {
                noHandleActor.chat(chat1, ignored -> {});
            } catch (Throwable error) {
                failure1.set(error);
            }
        });

        worker1.start();
        then(startedWithoutHandle.await(5, TimeUnit.SECONDS)).isTrue();
        then(noHandleActor.cancel(chat1)).isTrue();
        worker1.join(5000);
        then(worker1.isAlive()).isFalse();
        then(failure1.get()).isNull();
        noHandleHandler.get().onCompleteResponse(ChatResponse.builder().aiMessage(AiMessage.from("late")).build());
        then(chat1.messages()).noneMatch(ReplyMessage.class::isInstance);

        final CountDownLatch startedUnsupported = new CountDownLatch(1);
        final StreamingHandle unsupportedHandle = new StreamingHandle() {
            @Override
            public void cancel() {
                throw new UnsupportedFeatureException("not supported");
            }

            @Override
            public boolean isCancelled() {
                return false;
            }
        };
        final StreamingChatModel unsupportedModel = new StreamingChatModel() {
            @Override
            public void chat(ChatRequest request, StreamingChatResponseHandler handler) {
                handler.onPartialResponse(new PartialResponse("partial"), new PartialResponseContext(unsupportedHandle));
                startedUnsupported.countDown();
            }
        };

        final LangChain4jActor unsupportedActor = new LangChain4jActor(unsupportedModel, List.of(), "system");
        final Chat chat2 = new Chat(new PromptMessage("question"));
        final AtomicReference<Throwable> failure2 = new AtomicReference<>();
        final Thread worker2 = new Thread(() -> {
            try {
                unsupportedActor.chat(chat2, ignored -> {});
            } catch (Throwable error) {
                failure2.set(error);
            }
        });

        worker2.start();
        then(startedUnsupported.await(5, TimeUnit.SECONDS)).isTrue();
        then(unsupportedActor.cancel(chat2)).isTrue();
        worker2.join(5000);
        then(worker2.isAlive()).isFalse();
        then(failure2.get()).isNull();
        then(chat2.messages()).anySatisfy(m -> {
            then(m).isInstanceOf(ReplyMessage.class);
            then(((ReplyMessage) m).content()).isEqualTo("partial");
        });
    }

    @Test
    void stopping_one_chat_leaves_other_concurrent_chat_running() throws Exception {
        final CountDownLatch bothStarted = new CountDownLatch(2);
        final AtomicReference<StreamingChatResponseHandler> secondHandler = new AtomicReference<>();
        final StreamingChatModel model = new StreamingChatModel() {
            @Override
            public void chat(ChatRequest request, StreamingChatResponseHandler handler) {
                final String text = request.messages().getLast().toString();
                if (text.contains("second")) {
                    secondHandler.set(handler);
                }
                handler.onPartialResponse(new PartialResponse("partial"), new PartialResponseContext(new TestStreamingHandle()));
                bothStarted.countDown();
            }
        };

        final LangChain4jActor actor = new LangChain4jActor(model, List.of(), "system");
        final Chat chat1 = new Chat(new PromptMessage("first"));
        final Chat chat2 = new Chat(new PromptMessage("second"));

        final Thread worker1 = new Thread(() -> actor.chat(chat1, ignored -> {}));
        final Thread worker2 = new Thread(() -> actor.chat(chat2, ignored -> {}));
        worker1.start();
        worker2.start();
        then(bothStarted.await(5, TimeUnit.SECONDS)).isTrue();

        then(actor.cancel(chat1)).isTrue();
        worker1.join(5000);
        then(worker1.isAlive()).isFalse();
        then(worker2.isAlive()).isTrue();

        secondHandler.get().onCompleteResponse(ChatResponse.builder().aiMessage(AiMessage.from("done")).build());
        worker2.join(5000);
        then(worker2.isAlive()).isFalse();
        then(chat2.messages()).anySatisfy(m -> {
            then(m).isInstanceOf(ReplyMessage.class);
            then(((ReplyMessage) m).content()).isEqualTo("partial");
        });
    }

    @Test
    void stop_before_requested_tool_starts_prevents_tool_execution_and_follow_up_turn() throws Exception {
        final AtomicBoolean toolExecuted = new AtomicBoolean(false);
        final AtomicInteger modelCalls = new AtomicInteger(0);
        final CountDownLatch toolInvocationEmitted = new CountDownLatch(1);
        final ste.llm.tools.Tool tools = new ste.llm.tools.Tool() {
            @Tool("Run a test action")
            public String runAction(String arg) {
                toolExecuted.set(true);
                return "should not run";
            }
        };

        final StreamingChatModel model = new StreamingChatModel() {
            @Override
            public void chat(ChatRequest request, StreamingChatResponseHandler handler) {
                final int call = modelCalls.incrementAndGet();
                if (call == 1) {
                    final ToolExecutionRequest req = ToolExecutionRequest.builder()
                        .id("tool-1")
                        .name("runAction")
                        .arguments("{\"arg\":\"value\"}")
                        .build();
                    handler.onCompleteResponse(ChatResponse.builder()
                        .aiMessage(AiMessage.from(req))
                        .finishReason(FinishReason.TOOL_EXECUTION)
                        .build());
                } else {
                    handler.onCompleteResponse(ChatResponse.builder()
                        .aiMessage(AiMessage.from("follow-up"))
                        .build());
                }
            }
        };

        final LangChain4jActor actor = new LangChain4jActor(model, List.of(tools), "system");
        final Chat chat = new Chat(new PromptMessage("question"));
        final AtomicReference<Throwable> failure = new AtomicReference<>();
        final Thread worker = new Thread(() -> {
            try {
                actor.chat(chat, msg -> {
                    if (msg instanceof ToolInvocationMessage) {
                        actor.cancel(chat);
                        toolInvocationEmitted.countDown();
                    }
                });
            } catch (Throwable error) {
                failure.set(error);
            }
        });

        worker.start();
        then(toolInvocationEmitted.await(5, TimeUnit.SECONDS)).isTrue();
        worker.join(5000);

        then(worker.isAlive()).isFalse();
        then(failure.get()).isNull();
        then(toolExecuted.get()).isFalse();
        then(modelCalls.get()).isEqualTo(1);
    }

    @Test
    void stop_while_tool_is_executing_stops_chat_ignores_late_result_and_prevents_follow_up_model_turn() throws Exception {
        final CountDownLatch toolStarted = new CountDownLatch(1);
        final CountDownLatch releaseTool = new CountDownLatch(1);
        final CountDownLatch toolFinished = new CountDownLatch(1);
        final AtomicInteger modelCalls = new AtomicInteger(0);
        final ste.llm.tools.Tool tools = new ste.llm.tools.Tool() {
            @Tool("Run a slow action")
            public String slowAction(String arg) {
                toolStarted.countDown();
                try {
                    releaseTool.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    toolFinished.countDown();
                }
                return "late tool result";
            }
        };

        final StreamingChatModel model = new StreamingChatModel() {
            @Override
            public void chat(ChatRequest request, StreamingChatResponseHandler handler) {
                final int call = modelCalls.incrementAndGet();
                final Thread asyncStream = new Thread(() -> {
                    try {
                        if (call == 1) {
                            final ToolExecutionRequest req = ToolExecutionRequest.builder()
                                .id("tool-1")
                                .name("slowAction")
                                .arguments("{\"arg\":\"value\"}")
                                .build();
                            handler.onCompleteResponse(ChatResponse.builder()
                                .aiMessage(AiMessage.from(req))
                                .finishReason(FinishReason.TOOL_EXECUTION)
                                .build());
                        } else {
                            handler.onCompleteResponse(ChatResponse.builder()
                                .aiMessage(AiMessage.from("follow-up"))
                                .build());
                        }
                    } catch (java.util.concurrent.CancellationException ignored) {
                    }
                });
                asyncStream.setDaemon(true);
                asyncStream.start();
            }
        };

        final LangChain4jActor actor = new LangChain4jActor(model, List.of(tools), "system");
        final Chat chat = new Chat(new PromptMessage("question"));
        final AtomicReference<Throwable> failure = new AtomicReference<>();
        final Thread worker = new Thread(() -> {
            try {
                actor.chat(chat, ignored -> {});
            } catch (Throwable error) {
                failure.set(error);
            }
        });

        worker.start();
        then(toolStarted.await(5, TimeUnit.SECONDS)).isTrue();

        then(actor.cancel(chat)).isTrue();
        worker.join(5000);

        // Worker stopped without waiting for the slow tool
        then(worker.isAlive()).isFalse();
        then(failure.get()).isNull();

        // Now let the tool finish and verify no late result or follow-up model turn occurs
        releaseTool.countDown();
        then(toolFinished.await(5, TimeUnit.SECONDS)).isTrue();
        Thread.sleep(100);

        then(modelCalls.get()).isEqualTo(1);
        then(chat.messages()).noneMatch(ToolExecutionMessage.class::isInstance);
        then(chat.messages()).noneMatch(ErrorMessage.class::isInstance);
    }

    private static final class PausedStreamingChatModel implements StreamingChatModel {
        private final CountDownLatch partialReceived = new CountDownLatch(1);
        private final TestStreamingHandle handle = new TestStreamingHandle();

        @Override
        public List<ChatModelListener> listeners() {
            return List.of();
        }

        @Override
        public void chat(ChatRequest request, StreamingChatResponseHandler handler) {
            handler.onPartialResponse(
                new PartialResponse("partial response"),
                new PartialResponseContext(handle)
            );
            partialReceived.countDown();
        }

        @Override
        public Set<dev.langchain4j.model.chat.Capability> supportedCapabilities() {
            return StreamingChatModel.super.supportedCapabilities();
        }

        @Override
        public ChatRequestParameters defaultRequestParameters() {
            return StreamingChatModel.super.defaultRequestParameters();
        }

        @Override
        public ModelProvider provider() {
            return StreamingChatModel.super.provider();
        }
    }

    private static final class TestStreamingHandle implements StreamingHandle {
        private final AtomicBoolean cancelled = new AtomicBoolean();

        @Override
        public void cancel() {
            cancelled.set(true);
        }

        @Override
        public boolean isCancelled() {
            return cancelled.get();
        }

        private boolean cancelled() {
            return cancelled.get();
        }
    }
}
