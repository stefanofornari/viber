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
import javafx.scene.web.WebView;
import javafx.fxml.Initializable;
import io.github.raghultech.markdown.javafx.preview.MarkdownWebView;
import ste.ai.viber.cli.ViberApplication;
import ste.fx.control.actiontitledpane.ActionTitledPane;


import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

import ste.llm.chat.model.ChatMessage;
import ste.llm.chat.model.ErrorMessage;
import ste.llm.chat.model.PromptMessage;
import ste.llm.chat.model.ReplyMessage;
import ste.llm.chat.model.ThoughtMessage;
import ste.llm.chat.model.ToolExecutionMessage;
import ste.llm.chat.model.ToolInvocationMessage;

public class MessagePane extends ActionTitledPane implements Initializable {

    @FXML
    private WebView webView;

    @FXML
    private CopyButton copyButton;

    // the content of each message as received, which is what gets copied
    private final List<String> received = new ArrayList<>();

    private MarkdownWebView markdownPreview;
    private WebViewAutoHeight autoHeight;
    private StoryLinker storyLinker;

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
        this.autoHeight = new WebViewAutoHeight(this.webView, "message");
        this.storyLinker = new StoryLinker(this.webView.getEngine());
        this.webView.getEngine().setUserStyleSheetLocation(
            getClass().getResource("markdown.css").toExternalForm()
        );
        this.copyButton.content(() -> String.join("\n", received));
    }

    /**
     * Shows the story codes of the messages set from now on as links.
     *
     * @param links where to find and how to open the stories; null for no links
     */
    void storyLinks(StoryLinks links) {
        storyLinker.links(links);
    }

    public void message(ChatMessage message) {
        String content = message.content();
        String type = messageTypeFor(message);
        setText(message.role().name() + " / " + type);
        getStyleClass().removeAll("message-prompt", "message-reply", "message-thought", "message-tool", "message-error");
        getStyleClass().add(styleClassFor(message));

        autoHeight.label(setTextLabel(message, type));
        received.clear();
        received.add(content);
        markdownPreview.setContent(content);

        // Only prompts and replies are shown expanded; everything else starts collapsed.
        setExpanded("PROMPT".equals(type) || "REPLY".equals(type));
    }

    private static String setTextLabel(ChatMessage message, String type) {
        final String content = message.content();
        return type + " (" + (content == null ? 0 : content.length()) + " chars)";
    }

    public void appendMessage(ChatMessage message) {
        received.add(message.content());
        appendContent(message.content());
    }

    public void askToolResponse(String question, ToolExecutionMessage response) {
        message(response);
        applyAskToolResponseStyle();
        markdownPreview.setContent(formatAskToolResponse(question, response.content()));
    }

    public void appendAskToolResponse(String question, ToolExecutionMessage response) {
        applyAskToolResponseStyle();
        received.add(response.content());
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
