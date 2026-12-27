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

import java.util.function.Supplier;
import javafx.animation.PauseTransition;
import javafx.geometry.Bounds;
import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.util.Duration;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * A button that puts a text on the system clipboard and confirms it with a
 * "Copied!" tooltip.
 */
public class CopyButton extends Button {

    private Supplier<String> content = () -> "";

    public CopyButton() {
        setGraphic(new FontIcon("fth-copy"));
        getStyleClass().addAll("flat", "copy-button");
        setOnAction(event -> copy());
    }

    /**
     * @param content provides the text to copy when the button is used
     */
    public void content(Supplier<String> content) {
        this.content = content;
    }

    private void copy() {
        final ClipboardContent clipboard = new ClipboardContent();
        clipboard.putString(content.get());
        Clipboard.getSystemClipboard().setContent(clipboard);
        confirm();
    }

    private void confirm() {
        // there is nowhere to show the tooltip if the button is not on screen
        final Bounds bounds = localToScreen(getBoundsInLocal());
        if (bounds == null) {
            return;
        }

        final Tooltip tooltip = new Tooltip("Copied!");
        tooltip.show(this, bounds.getMinX() + bounds.getWidth() / 2 - 20, bounds.getMaxY() + 4);

        final PauseTransition pause = new PauseTransition(Duration.millis(1500));
        pause.setOnFinished(event -> tooltip.hide());
        pause.play();
    }
}
