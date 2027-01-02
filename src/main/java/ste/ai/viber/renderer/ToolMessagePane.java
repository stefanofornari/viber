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
import javafx.fxml.Initializable;
import javafx.scene.web.WebView;
import javafx.scene.web.WebEngine;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import org.w3c.dom.Document;
import io.github.raghultech.markdown.javafx.preview.MarkdownWebView;
import ste.ai.viber.cli.ViberApplication;
import ste.fx.control.actiontitledpane.ActionTitledPane;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import ste.llm.chat.model.ToolInvocationMessage;
import static ste.lloop.Loop.on;

public class ToolMessagePane extends ActionTitledPane implements Initializable {

    @FXML
    private ToolInvocationPane invocationPane;

    @FXML
    private WebView resultWebView;

    @FXML
    private CopyButton copyButton;

    // invocation and results as received, which is what gets copied
    private final List<String> received = new ArrayList<>();

    private MarkdownWebView markdownPreview;
    private WebViewAutoHeight autoHeight;
    private StoryLinker storyLinker;
    private boolean invocationSet = false;

    public ToolMessagePane() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("ToolMessagePane.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        getStyleClass().addAll("message", "message-tool");
        setExpanded(false);
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        this.markdownPreview = new MarkdownWebView(this.resultWebView, "", ViberApplication.HOST);
        this.resultWebView.getEngine().setUserStyleSheetLocation(
            getClass().getResource("markdown.css").toExternalForm()
        );

        this.autoHeight = new WebViewAutoHeight(resultWebView, "tool result");
        this.storyLinker = new StoryLinker(this.resultWebView.getEngine());

        copyButton.content(() -> String.join("\n", received));

        setMaxWidth(Double.MAX_VALUE);
        invocationPane.setMaxWidth(Double.MAX_VALUE);
        resultWebView.setMaxWidth(Double.MAX_VALUE);
    }

    // applies to the results appended from now on
    void storyLinks(StoryLinks links) {
        storyLinker.links(links);
    }

    public void invocation(String content) {
        invocationSet = true;
        received.add(content);
        invocationPane.rawContent(content);
        invocationPane.hideName();
        setText(invocationPane.toolName());
    }

    public void invocation(ToolInvocationMessage message) {
        invocationSet = true;
        received.add(message.content());
        // Handle special "input" tool case for display
        String displayName = "input".equals(message.invocation.name) ? "ask for the name" : message.invocation.name;
        invocationPane.nameLabel.setText(displayName);
        invocationPane.argumentsPanel.getChildren().clear();
        on(message.invocation.arguments.keys()).loop((key) -> {
            invocationPane.argumentsPanel.getChildren().add(
                new ArgumentChip(key, String.valueOf(message.invocation.arguments.get(key)))
            );
        });
        invocationPane.updateArgumentsVisibility();
        invocationPane.hideName();
        setText(displayName);
    }

    public void appendResult(String result) {
        if (!invocationSet) {
            setText("VIBER / " + invocationPane.toolName());
            invocationPane.setVisible(false);
        }
        received.add(result);
        String current = markdownPreview.getContent();
        String newContent = current == null || current.isEmpty() ? result : current + "\n\n" + result;
        markdownPreview.setContent(newContent);
    }

    public void executionSucceeded() {
        markExecution("✔");
    }

    public void executionFailed() {
        markExecution("✘");
    }

    private void markExecution(String marker) {
        String title = getText();
        if (!title.endsWith(marker)) {
            setText(title + " " + marker);
        }
    }

    String resultContent() {
        return markdownPreview.getContent();
    }
}
