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

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.TitledPane;
import javafx.scene.web.WebView;
import javafx.scene.web.WebEngine;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.fxml.Initializable;
import org.w3c.dom.Document;
import io.github.raghultech.markdown.javafx.preview.MarkdownWebView;
import ste.ai.viber.cli.ViberApplication;


import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;
import java.util.ResourceBundle;

import ste.llm.chat.model.ChatMessage;
import ste.llm.chat.model.ErrorMessage;
import ste.llm.chat.model.PromptMessage;
import ste.llm.chat.model.ReplyMessage;
import ste.llm.chat.model.ThoughtMessage;
import ste.llm.chat.model.ToolExecutionMessage;
import ste.llm.chat.model.ToolInvocationMessage;

public class MessagePane extends TitledPane implements Initializable {

    @FXML
    private WebView webView;

    private MarkdownWebView markdownPreview;
    private ChangeListener<Document> documentListener;

    public MessagePane() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("MessagePane.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        this.markdownPreview = new MarkdownWebView(this.webView, "", ViberApplication.HOST);
        this.webView.getEngine().setUserStyleSheetLocation(
            getClass().getResource("markdown.css").toExternalForm()
        );
    }

    public void message(ChatMessage message) {
        String content = message.content();
        String type = messageTypeFor(message);
        setText(message.role().name() + " / " + type);
        getStyleClass().removeAll("message-prompt", "message-reply", "message-thought", "message-tool", "message-error");
        getStyleClass().add(styleClassFor(message));

        markdownPreview.setContent(content);

        // Only prompts and replies are shown expanded; everything else starts collapsed.
        setExpanded("PROMPT".equals(type) || "REPLY".equals(type));

        WebEngine engine = webView.getEngine();
        if (documentListener != null) {
            engine.documentProperty().removeListener(documentListener);
        }
        engine.documentProperty().addListener(documentListener = (obs, oldDoc, newDoc) -> {
            if (newDoc != null) {
                Platform.runLater(() -> {
                    try {
                        final Object height = engine.executeScript("document.body.scrollHeight");
                        if (height instanceof Number h) {
                            webView.setPrefHeight(h.doubleValue());
                        }
                    } catch (Exception e) {
                        webView.setPrefHeight(40);
                    }
                });
            }
        });
    }

    public void appendMessage(ChatMessage message) {
        appendContent(message.content());
    }

    public void askToolResponse(String question, ToolExecutionMessage response) {
        message(response);
        applyAskToolResponseStyle();
        markdownPreview.setContent(formatAskToolResponse(question, response.content()));
    }

    public void appendAskToolResponse(String question, ToolExecutionMessage response) {
        applyAskToolResponseStyle();
        appendContent(formatAskToolResponse(question, response.content()));
    }

    private void applyAskToolResponseStyle() {
        getStyleClass().remove("message-tool");
        if (!getStyleClass().contains("message-tool-response")) {
            getStyleClass().add("message-tool-response");
        }
    }

    private void appendContent(String content) {
        String current = markdownPreview.getContent();
        String newContent = current == null || current.isEmpty()
            ? content
            : current + "\n\n" + content;
        markdownPreview.setContent(newContent);
    }

    private String formatAskToolResponse(String question, String response) {
        String quotedQuestion = question
            .replace("\\", "\\\\")
            .replace("*", "\\*")
            .replace("\r\n", " ")
            .replace('\n', ' ')
            .replace('\r', ' ');
        String indentedResponse = java.util.Arrays.stream(response.split("\\R", -1))
            .map(line -> "&nbsp;&nbsp;&nbsp;&nbsp;" + line)
            .collect(java.util.stream.Collectors.joining("\n"));
        return "▷ *" + quotedQuestion + "*  \n" + indentedResponse;
    }

    String content() {
        return markdownPreview.getContent();
    }

    public static String messageTypeFor(ChatMessage message) {
        return switch (message) {
            case PromptMessage ignored -> "PROMPT";
            case ReplyMessage ignored -> "REPLY";
            case ThoughtMessage ignored -> "THOUGHT";
            case ToolInvocationMessage ignored -> "TOOL_EXECUTION_REQUEST";
            case ToolExecutionMessage ignored -> "TOOL_EXECUTION_RESPONSE";
            case ErrorMessage ignored -> "ERROR";
        };
    }

    private static String styleClassFor(ChatMessage message) {
        return switch (message) {
            case PromptMessage ignored -> "message-prompt";
            case ReplyMessage ignored -> "message-reply";
            case ThoughtMessage ignored -> "message-thought";
            case ToolInvocationMessage ignored -> "message-tool";
            case ToolExecutionMessage ignored -> "message-tool";
            case ErrorMessage ignored -> "message-error";
        };
    }
}
