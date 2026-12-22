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

import java.util.logging.Level;
import java.util.logging.Logger;
import javafx.animation.PauseTransition;
import javafx.concurrent.Worker;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.util.Duration;
import ste.lazyjava.safe.Safe;

/**
 * Keeps the preferred height of a {@link WebView} equal to the height of its
 * content, so that the page never needs its own scrollbar and no space is
 * wasted below it.
 *
 * <p>The height is measured again, with a debounce, whenever something that
 * can change it happens: a new document, the load completing, a late
 * stylesheet or script arriving (a second measure shortly after the load), the
 * view being laid out with a different width (text wraps differently), or the
 * view becoming visible. A view that is not laid out yet (width 0) is not
 * measured, because the content would wrap at the wrong width. The content
 * height is read from the bounding box of the {@code html} element, which does
 * not depend on the current viewport size, unlike {@code scrollHeight}.</p>
 *
 * <p>Every measurement is logged at {@code FINE} level by the logger
 * {@code ste.ai.viber.renderer.WebViewAutoHeight}, to help troubleshooting.</p>
 */
final class WebViewAutoHeight implements Safe {

    private static final Logger LOG = Logger.getLogger(WebViewAutoHeight.class.getName());

    static final Duration DEBOUNCE = Duration.millis(100);
    static final Duration SETTLE = Duration.millis(600);
    static final double FALLBACK_HEIGHT = 40;

    /**
     * The tallest a view can be, in device pixels: a taller one cannot be painted
     * (the texture is limited to 16384 pixels), which breaks the whole window.
     * Longer pages scroll inside the view.
     */
    static final double MAX_TEXTURE_HEIGHT = 16000;

    // the look of the page is the one of the markdown library, tightened so
    // that it does not add white space around the content, with the text of the
    // size of the labels of the rest of the UI (the library default is 16px)
    private static final String FIT_STYLE =
        "html{overflow-y:hidden}"
        + "body{padding:8px 12px !important;font-size:13px !important}"
        + "body>*:first-child{margin-top:0 !important}";

    private static final String INJECT_STYLE =
        "(function(){var s=document.getElementById('viber-fit');"
        + "if(!s){s=document.createElement('style');s.id='viber-fit';document.head.appendChild(s);}"
        + "s.textContent='" + FIT_STYLE + "';})()";

    private static final String MEASURE =
        "(function(){var e=document.documentElement,b=document.body;"
        + "return [Math.ceil(e.getBoundingClientRect().height),e.scrollHeight,"
        + "b?b.scrollHeight:-1,b?b.offsetHeight:-1,document.readyState].join(',');})()";

    private final WebView view;
    private final WebEngine engine;
    private final PauseTransition debounce = new PauseTransition(DEBOUNCE);
    private final PauseTransition settle = new PauseTransition(SETTLE);
    private String label;
    private String lastTrigger = "init";

    /**
     * Starts keeping the height of the given view fitted to its content.
     *
     * @param view the view to size, never null
     * @param label a short name for the logs, never blank
     */
    WebViewAutoHeight(WebView view, String label) {
        requireNonNull(view, "view");
        requireNonBlank(label, "label");
        this.view = view;
        this.engine = view.getEngine();
        this.label = label;

        debounce.setOnFinished(e -> measure());
        settle.setOnFinished(e -> schedule("settle"));

        engine.getLoadWorker().stateProperty().addListener((o, was, state) -> {
            LOG.log(Level.FINE, "[{0}] load state {1}", new Object[] {this.label, state});
            if (state == Worker.State.SUCCEEDED) {
                inject();
                schedule("loaded");
                // external stylesheets and scripts may change the layout after the load
                settle.playFromStart();
            } else if (state == Worker.State.FAILED) {
                LOG.log(Level.WARNING, "[{0}] load failed: {1}",
                    new Object[] {this.label, engine.getLoadWorker().getException()});
            }
        });
        engine.documentProperty().addListener((o, was, doc) -> {
            if (doc != null) {
                schedule("document");
            }
        });
        view.widthProperty().addListener((o, was, now) -> {
            schedule("width " + was + " -> " + now);
            // the page may lay out at the new width after the first measure
            settle.playFromStart();
        });
        view.visibleProperty().addListener((o, was, now) -> {
            if (now) {
                schedule("visible");
            }
        });
        view.sceneProperty().addListener((o, was, now) -> {
            if (now != null) {
                schedule("scene");
            }
        });
    }

    /**
     * Changes the name used in the logs, e.g. to tell which message the view shows.
     *
     * @param label the new name, never blank
     */
    void label(String label) {
        requireNonBlank(label, "label");
        this.label = label;
    }

    /**
     * Asks for a new measure, to be done after the debounce time.
     *
     * @param trigger why, for the logs
     */
    void schedule(String trigger) {
        lastTrigger = trigger;
        debounce.playFromStart();
    }

    private void inject() {
        try {
            engine.executeScript(INJECT_STYLE);
        } catch (Exception x) {
            LOG.log(Level.FINE, "[{0}] cannot adjust the page style: {1}", new Object[] {label, x.toString()});
        }
    }

    // the render scale of the window (e.g. 2 on a hi-dpi screen) multiplies the size of the texture
    private double maxHeight() {
        final double scale = view.getScene() != null && view.getScene().getWindow() != null
            ? Math.max(1, view.getScene().getWindow().getRenderScaleY()) : 1;
        return Math.floor(MAX_TEXTURE_HEIGHT / scale);
    }

    private void measure() {
        final double width = view.getWidth();
        final double before = view.getPrefHeight();
        if (view.getScene() == null || width <= 0) {
            LOG.log(Level.FINE, "[{0}] skip measure ({1}): not laid out yet (scene={2}, width={3})",
                new Object[] {label, lastTrigger, view.getScene() != null, width});
            return;
        }
        try {
            final String[] r = String.valueOf(engine.executeScript(MEASURE)).split(",");
            final double content = Double.parseDouble(r[0]);
            final double height = Math.min(content, maxHeight());
            if (height <= 0) {
                LOG.log(Level.FINE, "[{0}] ignore measure ({1}): empty content ({2})",
                    new Object[] {label, lastTrigger, String.join(",", r)});
                return;
            }
            // a page taller than the view scrolls inside it
            engine.executeScript("document.documentElement.style.overflowY='" + (content > height ? "auto" : "hidden") + "'");
            final boolean changed = Math.abs(height - before) >= 1;
            if (changed) {
                view.setPrefHeight(height);
            }
            LOG.log(Level.FINE,
                "[{0}] measure ({1}): width={2} rect={3} html.scrollHeight={4} body.scrollHeight={5} "
                + "body.offsetHeight={6} readyState={7} prefHeight {8} -> {9}{10}",
                new Object[] {label, lastTrigger, width, r[0], r[1], r[2], r[3], r[4], before,
                    changed ? height : before, changed ? "" : " (unchanged)"});
        } catch (Exception x) {
            LOG.log(Level.WARNING, "[{0}] measure failed ({1}): {2}", new Object[] {label, lastTrigger, x.toString()});
            if (before <= 0) {
                view.setPrefHeight(FALLBACK_HEIGHT);
            }
        }
    }
}
