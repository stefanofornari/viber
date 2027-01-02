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

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import javafx.application.Platform;
import javafx.concurrent.Worker;
import javafx.scene.web.WebEngine;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.Text;
import org.w3c.dom.events.EventTarget;
import ste.ai.viber.storyeditor.StoryCodes;

/**
 * Turns the story codes in the text of a page into links, each time the engine
 * loads a page. Existing links are left as they are.
 */
final class StoryLinker {

    private static final Set<String> SKIPPED = Set.of("a", "script", "style", "button");
    // searched as a single text, as syntax highlighting splits it into elements
    private static final Set<String> CODE = Set.of("code", "pre");

    private final WebEngine engine;
    private StoryLinks links;
    // the existing stories, read once per page and only if the page may have codes
    private Set<String> stories;

    StoryLinker(final WebEngine engine) {
        this.engine = engine;
        engine.getLoadWorker().stateProperty().addListener((o, was, state) -> {
            if (state == Worker.State.SUCCEEDED) {
                link();
            }
        });
    }

    /** @param links where to find and how to open the stories; null for no links */
    void links(final StoryLinks links) {
        this.links = links;
    }

    private void link() {
        final Document document = engine.getDocument();
        if (links == null || document == null) {
            return;
        }
        final Node body = document.getElementsByTagName("body").item(0);
        if (body == null) {
            return;
        }
        stories = null;
        final StoryCodes codes = new StoryCodes(this::exists);
        // collected first, as linking changes the tree
        final List<List<Text>> runs = new ArrayList<>();
        collect(body, runs, null);
        for (final List<Text> run : runs) {
            link(document, run, codes);
        }
    }

    private boolean exists(final String id) {
        if (stories == null) {
            stories = links.stories().get();
        }
        return stories.contains(id);
    }

    // Each run is a text to search: a text node, or all those of a piece of code
    private void collect(final Node node, final List<List<Text>> runs, final List<Text> code) {
        for (Node child = node.getFirstChild(); child != null; child = child.getNextSibling()) {
            final String name = child.getNodeName().toLowerCase();
            if (child.getNodeType() == Node.TEXT_NODE) {
                if (code != null) {
                    code.add((Text) child);
                } else {
                    runs.add(List.of((Text) child));
                }
            } else if (child.getNodeType() == Node.ELEMENT_NODE && !SKIPPED.contains(name)) {
                if (code == null && CODE.contains(name)) {
                    final List<Text> texts = new ArrayList<>();
                    collect(child, runs, texts);
                    runs.add(texts);
                } else {
                    collect(child, runs, code);
                }
            }
        }
    }

    // a code spanning several text nodes gets a link on each of its parts
    private void link(final Document document, final List<Text> run, final StoryCodes codes) {
        final StringBuilder joined = new StringBuilder();
        for (final Text text : run) {
            joined.append(text.getData());
        }
        final List<StoryCodes.Match> matches = codes.find(joined.toString());
        int offset = 0;
        for (final Text text : run) {
            final int start = offset;
            final int length = text.getData().length();
            offset += length;
            link(document, text, matches.stream()
                .filter(m -> m.start() < start + length && m.end() > start)
                .map(m -> new StoryCodes.Match(
                    Math.max(m.start() - start, 0), Math.min(m.end() - start, length), m.id()))
                .toList());
        }
    }

    private void link(final Document document, final Text text, final List<StoryCodes.Match> matches) {
        if (matches.isEmpty()) {
            return;
        }
        final String data = text.getData();
        final Node parent = text.getParentNode();
        int from = 0;
        for (final StoryCodes.Match match : matches) {
            parent.insertBefore(document.createTextNode(data.substring(from, match.start())), text);
            parent.insertBefore(anchor(document, data.substring(match.start(), match.end()), match.id()), text);
            from = match.end();
        }
        text.setData(data.substring(from));
    }

    private Element anchor(final Document document, final String code, final String id) {
        final Element anchor = document.createElement("a");
        anchor.setAttribute("class", "story-link");
        anchor.setAttribute("data-story", id);
        anchor.setAttribute("title", "Open " + id);
        anchor.appendChild(document.createTextNode(code));
        final StoryLinks target = links;
        ((EventTarget) anchor).addEventListener("click", event -> {
            event.preventDefault();
            // not from inside the web engine callback, as a window may open
            Platform.runLater(() -> target.open().accept(id));
        }, false);
        return anchor;
    }
}
