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
package ste.ai.viber.sound;

import java.util.List;
import java.util.Map;
import javafx.scene.control.ListCell;
import javafx.scene.image.Image;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.BackgroundImage;
import javafx.scene.layout.BackgroundPosition;
import javafx.scene.layout.BackgroundRepeat;
import javafx.scene.layout.BackgroundSize;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import ste.ai.viber.renderer.BackgroundPattern;

/**
 * A list cell that shows a {@link BackgroundPattern} with its name and a small
 * sample of the pattern.
 */
public class BackgroundPatternCell extends ListCell<BackgroundPattern> {

    /** Width of the pattern sample. */
    public static final double SAMPLE_WIDTH = 64;
    /** Height of the pattern sample. */
    public static final double SAMPLE_HEIGHT = 24;

    private static final String PATTERNS = "/ste/ai/viber/ui/patterns/";
    // the sample is drawn on the colour of the chat canvas (-fx-viber-color-bg); the background is
    // set in code because a CSS background would replace the pattern image
    private static final Color CANVAS_COLOR = Color.web("#f9f6f1");

    private final Map<BackgroundPattern, String> labels;

    /**
     * Creates a cell that names the patterns with the given labels.
     *
     * @param labels the label of each pattern
     */
    public BackgroundPatternCell(final Map<BackgroundPattern, String> labels) {
        this.labels = labels;
    }

    @Override
    public void updateItem(final BackgroundPattern pattern, final boolean empty) {
        super.updateItem(pattern, empty);
        if (empty || pattern == null) {
            setText(null);
            setGraphic(null);
            return;
        }
        setText(labels.get(pattern));
        setGraphic(sample(pattern));
    }

    private Region sample(final BackgroundPattern pattern) {
        final Region sample = new Region();
        sample.getStyleClass().add("background-pattern-sample");
        sample.setMinSize(SAMPLE_WIDTH, SAMPLE_HEIGHT);
        sample.setPrefSize(SAMPLE_WIDTH, SAMPLE_HEIGHT);
        sample.setMaxSize(SAMPLE_WIDTH, SAMPLE_HEIGHT);
        final Image tile = (pattern.tile() == null)
            ? null : new Image(getClass().getResource(PATTERNS + pattern.tile()).toExternalForm());
        final List<BackgroundImage> images = (tile == null)
            ? List.of()
            : List.of(new BackgroundImage(
                tile, BackgroundRepeat.REPEAT, BackgroundRepeat.REPEAT, BackgroundPosition.DEFAULT,
                // a tile taller than the sample (the logo) is halved, so that a whole motif is visible
                (tile.getHeight() > SAMPLE_HEIGHT)
                    ? new BackgroundSize(tile.getWidth() / 2, tile.getHeight() / 2, false, false, false, false)
                    : BackgroundSize.DEFAULT));
        sample.setBackground(new Background(List.of(new BackgroundFill(CANVAS_COLOR, null, null)), images));
        return sample;
    }
}
