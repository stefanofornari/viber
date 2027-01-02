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

import io.github.raghultech.markdown.javafx.preview.MarkdownWebView;
import javafx.application.Platform;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.Pane;
import javafx.scene.web.WebView;
import ste.ai.viber.cli.ViberApplication;

/**
 * The markdown content of a message pane, rendered only when the pane is
 * expanded: a pane never expanded has no web view. Rendering happens in a later
 * pulse, so that content changed many times in a row is rendered once, and not
 * at all if the pane is collapsed in the meantime.
 */
final class LazyMarkdownView {

    private final TitledPane pane;
    private final Pane container;
    private String label;
    private String content = "";
    private StoryLinks storyLinks;
    private boolean dirty;
    private boolean scheduled;

    private MarkdownWebView markdownPreview;
    private WebViewAutoHeight autoHeight;
    private StoryLinker storyLinker;

    /**
     * @param pane the pane whose expansion triggers the rendering
     * @param container where to put the web view, once needed
     * @param label a short name for the logs, never blank
     */
    LazyMarkdownView(TitledPane pane, Pane container, String label) {
        this.pane = pane;
        this.container = container;
        this.label = label;
        pane.expandedProperty().addListener((o, was, now) -> scheduleRender());
    }

    /** @return the markdown content, rendered or not */
    String content() {
        return content;
    }

    void content(String content) {
        this.content = content;
        dirty = true;
        scheduleRender();
    }

    /** Changes the name used in the logs. */
    void label(String label) {
        this.label = label;
        if (autoHeight != null) {
            autoHeight.label(label);
        }
    }

    // applies to the content rendered from now on
    void storyLinks(StoryLinks links) {
        this.storyLinks = links;
        if (storyLinker != null) {
            storyLinker.links(links);
        }
    }

    private void scheduleRender() {
        if (dirty && !scheduled && pane.isExpanded()) {
            scheduled = true;
            Platform.runLater(this::render);
        }
    }

    private void render() {
        scheduled = false;
        if (!dirty || !pane.isExpanded()) {
            return;
        }
        if (markdownPreview == null) {
            createView();
        }
        dirty = false;
        markdownPreview.setContent(content);
    }

    private void createView() {
        final WebView view = new WebView();
        view.setPrefHeight(0);
        view.setMaxWidth(Double.MAX_VALUE);
        markdownPreview = new MarkdownWebView(view, "", ViberApplication.HOST);
        view.getEngine().setUserStyleSheetLocation(
            getClass().getResource("markdown.css").toExternalForm()
        );
        autoHeight = new WebViewAutoHeight(view, label);
        storyLinker = new StoryLinker(view.getEngine());
        storyLinker.links(storyLinks);
        container.getChildren().add(view);
    }
}
