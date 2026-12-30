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

/**
 * The subtle decorative pattern shown on the background of the
 * {@link ChatCanvas}, behind the chats.
 */
public enum BackgroundPattern {
    /** The plain background, with no pattern. */
    NONE(null),
    /** Sparse dots. */
    DOTS("dots.png"),
    /** Dense dots. */
    DENSE_DOTS("dense-dots.png"),
    /** A grid of thin lines. */
    GRID("grid.png"),
    /** Thin diagonal lines. */
    DIAGONAL_LINES("diagonal-lines.png"),
    /** The Viber logo, slightly rotated. */
    VIBER_LOGO("viber-logo.png");

    private final String tile;

    BackgroundPattern(final String tile) {
        this.tile = tile;
    }

    /**
     * @return the file name of the image tile repeated on the canvas, or null
     *         for {@link #NONE}
     */
    public String tile() {
        return tile;
    }

    /**
     * @return the style class added to the canvas when this pattern is shown,
     *         or null for {@link #NONE}
     */
    public String styleClass() {
        return (tile == null) ? null : "pattern-" + tile.replace(".png", "");
    }
}
