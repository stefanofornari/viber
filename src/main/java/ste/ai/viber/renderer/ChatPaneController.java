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
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TitledPane;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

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
    private StackPane root;

    @FXML
    private ScrollPane chatScrollPane;

    @FXML
    private Button newMessagesIndicator;

    @FXML
    private VBox messagesContainer;

    private boolean followLatest = true;
    private boolean adjustingForNewContent;
    private boolean autoHeight;
    private double knownContentHeight;
    private String lastMessageType = null;
    private Node lastMessagePane = null;
    private final Deque<PendingToolResult> pendingToolResults = new ArrayDeque<>();
    private final Map<ChatMessage, Node> messagePanes = new IdentityHashMap<>();

    @FXML
    private void initialize() {
        FontIcon downArrow = FontIcon.of(Feather.ARROW_DOWN);
        downArrow.setIconSize(14);
        newMessagesIndicator.setGraphic(downArrow);
        StackPane.setAlignment(newMessagesIndicator, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(newMessagesIndicator, new Insets(0, 12, 12, 0));

        newMessagesIndicator.setOnAction(event -> {
            scrollToBottom();
            Platform.runLater(() -> {
                if (followLatest) {
                    scrollToBottom();
                }
            });
        });

        chatScrollPane.addEventFilter(ScrollEvent.SCROLL, this::handleScroll);
        chatScrollPane.vvalueProperty().addListener((o, was, now) -> {
            if (!adjustingForNewContent
                && Math.abs(messagesContainer.getLayoutBounds().getHeight() - knownContentHeight) < 0.01) {
                followLatest = isAtBottom();
                if (followLatest) {
                    hideNewMessagesIndicator();
                }
            }
        });
        messagesContainer.heightProperty().addListener((o, was, now) -> {
            Platform.runLater(() -> {
                knownContentHeight = messagesContainer.getLayoutBounds().getHeight();
                if (followLatest) {
                    scrollToBottom();
                } else {
                    showNewMessagesIndicatorIfScrolledUp();
                }
            });
        });
    }

    // Without overflow there is nothing to scroll, so new content must be followed
    private boolean isAtBottom() {
        return messagesContainer.getLayoutBounds().getHeight() <= chatScrollPane.getViewportBounds().getHeight()
            || chatScrollPane.getVvalue() >= chatScrollPane.getVmax() - 0.001;
    }

    private void showNewMessagesIndicatorIfScrolledUp() {
        // on the canvas the chat never scrolls: the canvas shows the ribbon of the chat
        if (!autoHeight && !followLatest) {
            newMessagesIndicator.setVisible(true);
            newMessagesIndicator.setManaged(true);
        }
    }

    private void hideNewMessagesIndicator() {
        newMessagesIndicator.setVisible(false);
        newMessagesIndicator.setManaged(false);
    }

    private void scrollToBottom() {
        followLatest = true;
        adjustingForNewContent = true;
        chatScrollPane.layout();
        chatScrollPane.setVvalue(chatScrollPane.getVmax());
        adjustingForNewContent = false;
        hideNewMessagesIndicator();
    }

    /**
     * Makes the pane as high as its messages and removes its scrollbars, so
     * that the chat takes all the space it needs and the canvas scrolls.
     */
    void autoHeight() {
        autoHeight = true;
        hideNewMessagesIndicator();
        chatScrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        chatScrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        messagesContainer.setMinHeight(80);
        chatScrollPane.prefViewportHeightProperty().bind(messagesContainer.heightProperty());
        root.setPrefHeight(javafx.scene.layout.Region.USE_COMPUTED_SIZE);
    }

    ScrollPane chatScrollPane() {
        return chatScrollPane;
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
            if (scrollPane == chatScrollPane) {
                followLatest = isAtBottom();
                if (followLatest) {
                    hideNewMessagesIndicator();
                }
            }
        }
        return true;
    }

    public void addMessage(Node messageNode) {
        if (messageNode instanceof javafx.scene.layout.Region region) {
            region.setMaxWidth(Double.MAX_VALUE);
        }
        final boolean shouldFollow = followLatest;
        messagesContainer.getChildren().add(messageNode);
        if (shouldFollow) {
            Platform.runLater(() -> {
                if (followLatest) {
                    scrollToBottom();
                }
            });
        } else {
            Platform.runLater(this::showNewMessagesIndicatorIfScrolledUp);
        }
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