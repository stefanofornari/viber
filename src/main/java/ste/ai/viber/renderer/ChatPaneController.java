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

package ste.ai.viber.renderer;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TitledPane;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.VBox;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import ste.llm.chat.model.ChatMessage;
import ste.llm.chat.model.ErrorMessage;
import ste.llm.chat.model.ToolExecutionMessage;
import ste.llm.chat.model.ToolInvocationMessage;


public class ChatPaneController {

    @FXML
    private ScrollPane root;

    @FXML
    private VBox messagesContainer;

    private boolean followLatest = true;
    private double knownContentHeight = 0;
    private String lastMessageType = null;
    private Node lastMessagePane = null;
    private final Deque<PendingToolResult> pendingToolResults = new ArrayDeque<>();
    private final Map<ChatMessage, Node> messagePanes = new IdentityHashMap<>();

    @FXML
    private void initialize() {
        root.addEventFilter(ScrollEvent.SCROLL, this::handleScroll);
        root.vvalueProperty().addListener((o, was, now) -> {
            // ScrollPane resets the value on its own when the content starts overflowing:
            // only changes with a stable content height are made by the user
            if (messagesContainer.getLayoutBounds().getHeight() == knownContentHeight) {
                followLatest = isAtBottom();
            }
        });
        messagesContainer.heightProperty().addListener((o, was, now) -> {
            knownContentHeight = now.doubleValue();
            if (followLatest) {
                Platform.runLater(() -> root.setVvalue(root.getVmax()));
            }
        });
    }

    // Without overflow there is nothing to scroll, so new content must be followed
    private boolean isAtBottom() {
        return messagesContainer.getLayoutBounds().getHeight() <= root.getViewportBounds().getHeight()
            || root.getVvalue() >= root.getVmax() - 0.001;
    }

    private void handleScroll(ScrollEvent event) {
        Node target = event.getTarget() instanceof Node node ? node : root;
        if (event.getDeltaY() != 0) {
            scrollAxis(target, event.getDeltaY(), false);
        }
        if (event.getDeltaX() != 0) {
            scrollAxis(target, event.getDeltaX(), true);
        }
        event.consume();
    }

    private void scrollAxis(Node target, double delta, boolean horizontal) {
        Node current = target;
        while (current != null) {
            if (current instanceof ScrollPane scrollPane && scrollBy(scrollPane, delta, horizontal)) {
                return;
            }
            current = current.getParent();
        }
    }

    private boolean scrollBy(ScrollPane scrollPane, double delta, boolean horizontal) {
        Node content = scrollPane.getContent();
        if (content == null) {
            return false;
        }

        double contentSize = horizontal
            ? content.getLayoutBounds().getWidth()
            : content.getLayoutBounds().getHeight();
        double viewportSize = horizontal
            ? scrollPane.getViewportBounds().getWidth()
            : scrollPane.getViewportBounds().getHeight();
        double overflow = contentSize - viewportSize;
        if (overflow <= 0) {
            return false;
        }

        double min = horizontal ? scrollPane.getHmin() : scrollPane.getVmin();
        double max = horizontal ? scrollPane.getHmax() : scrollPane.getVmax();
        double current = horizontal ? scrollPane.getHvalue() : scrollPane.getVvalue();
        double direction = horizontal ? 1 : -1;
        double next = Math.max(min, Math.min(max, current + direction * delta / overflow * (max - min)));
        if (next == current) {
            return false;
        }

        if (horizontal) {
            scrollPane.setHvalue(next);
        } else {
            scrollPane.setVvalue(next);
        }
        return true;
    }

    public void addMessage(Node messageNode) {
        if (messageNode instanceof javafx.scene.layout.Region region) {
            region.setMaxWidth(Double.MAX_VALUE);
        }
        messagesContainer.getChildren().add(messageNode);
    }

    /**
     * Appends a message to this chat pane. This method is called from the LC4J background thread
     * via the onMessage callback, so all UI updates are wrapped in Platform.runLater.
     *
     * <p>Consecutive messages of the same type are grouped into a single
     * pane. Regular tool invocations and their results are grouped into a
     * {@link ToolMessagePane}.</p>
     *
     * <p>AskTools questions are displayed separately in a {@link QuestionsPane}
     * above the prompt. Their execution results are displayed as tool response
     * messages in the chat, without a tool invocation pane.</p>
     *
     * @param message the message to append
     */
    public void appendMessage(ChatMessage message) {
        Platform.runLater(() -> doAppendMessage(message));
    }

    private void doAppendMessage(ChatMessage message) {
        switch (message) {
            case ToolInvocationMessage invocation -> {
                handleToolInvocation(invocation);
            }
            case ToolExecutionMessage execution -> handleToolExecution(execution);
            case ErrorMessage error -> handleToolExecutionError(error);
            default -> handleRegularMessage(message);
        }
    }

    private void handleToolInvocation(ToolInvocationMessage invocation) {
        if (isAskTool(invocation.invocation.name)) {
            String question = invocation.invocation.arguments.optString("question", "");
            pendingToolResults.addLast(new PendingToolResult(question, null));
            return;
        }

        ToolMessagePane pane = new ToolMessagePane();
        pane.invocation(invocation);
        addMessage(pane);
        lastMessagePane = pane;
        messagePanes.put(invocation, pane);
        lastMessageType = "TOOL_INVOCATION";
        pendingToolResults.addLast(new PendingToolResult(null, pane));
    }

    private void handleToolExecution(ToolExecutionMessage execution) {
        PendingToolResult pending = pendingToolResults.pollFirst();
        if (pending != null && pending.isAskTool()) {
            handleAskToolResponse(pending.question(), execution);
            messagePanes.put(execution, lastMessagePane);
            return;
        }
        if (pending != null && pending.pane() != null) {
            appendToolExecutionResult(pending.pane(), execution);
            messagePanes.put(execution, pending.pane());
            return;
        }
        if ("TOOL_EXECUTION_RESPONSE".equals(lastMessageType)) {
            handleRegularMessage(execution);
            return;
        }
        if (lastMessagePane instanceof ToolMessagePane toolPane) {
            appendToolExecutionResult(toolPane, execution);
            messagePanes.put(execution, toolPane);
        } else {
            ToolMessagePane pane = new ToolMessagePane();
            appendToolExecutionResult(pane, execution);
            addMessage(pane);
            lastMessagePane = pane;
            messagePanes.put(execution, pane);
            lastMessageType = "TOOL_EXECUTION";
        }
    }

    private void appendToolExecutionResult(ToolMessagePane pane, ToolExecutionMessage execution) {
        pane.appendResult(execution.content());
        if ("TOOL_EXECUTION_RESPONSE".equals(MessagePane.messageTypeFor(execution))) {
            pane.executionSucceeded();
        }
    }

    private void handleToolExecutionError(ErrorMessage error) {
        PendingToolResult pending = pendingToolResults.pollFirst();
        if (pending != null && pending.pane() != null) {
            ToolMessagePane failedPane = pending.pane();
            failedPane.appendResult(error.content());
            failedPane.executionFailed();
            messagePanes.put(error, failedPane);
            return;
        }
        handleRegularMessage(error);
    }

    private void handleAskToolResponse(String question, ToolExecutionMessage response) {
        if (lastMessagePane instanceof MessagePane pane
            && "TOOL_EXECUTION_RESPONSE".equals(lastMessageType)) {
            pane.appendAskToolResponse(question, response);
            return;
        }

        MessagePane pane = new MessagePane();
        pane.askToolResponse(question, response);
        addMessage(pane);
        lastMessagePane = pane;
        lastMessageType = "TOOL_EXECUTION_RESPONSE";
    }

    private boolean isAskTool(String toolName) {
        return "AskQuestion".equals(toolName)
            || "AskSingleChoice".equals(toolName)
            || "AskMultipleChoice".equals(toolName)
            || "AskConfirmation".equals(toolName);
    }

    private void handleRegularMessage(ChatMessage message) {
        String type = MessagePane.messageTypeFor(message);
        if (!type.equals(lastMessageType) || lastMessagePane == null) {
            MessagePane messagePane = new MessagePane();
            lastMessagePane = messagePane;
            messagePane.message(message);
            addMessage(messagePane);
            lastMessageType = type;
        } else {
            ((MessagePane) lastMessagePane).appendMessage(message);
        }
        messagePanes.put(message, lastMessagePane);
    }

    public void clear() {
        messagesContainer.getChildren().clear();
        lastMessageType = null;
        lastMessagePane = null;
        pendingToolResults.clear();
        messagePanes.clear();
    }

    public List<Node> messagesContainerChildren() {
        return new ArrayList<>(messagesContainer.getChildren());
    }

    Optional<Boolean> messagePaneExpanded(ChatMessage message) {
        Node pane = messagePanes.get(message);
        return pane instanceof TitledPane titledPane
            ? Optional.of(titledPane.isExpanded())
            : Optional.empty();
    }

    private record PendingToolResult(String question, ToolMessagePane pane) {
        boolean isAskTool() {
            return question != null;
        }
    }
}