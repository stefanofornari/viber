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

package ste.ai.viber.cli;

import java.util.prefs.Preferences;
import ste.ai.viber.renderer.BackgroundPattern;
import ste.ai.viber.renderer.MessageOrder;

/**
 * Persists the chat settings of the standalone application (the order of the
 * messages in the chats and the background pattern of the chat canvas) using the Java Preferences API, in the Viber user
 * node next to the sound settings.
 */
public class ChatSettings {

    static final String NODE = "/ste/ai/viber/chat";
    private static final String KEY_MESSAGE_ORDER = "message.order";
    private static final String KEY_BACKGROUND_PATTERN = "background.pattern";

    private final Preferences preferences;

    /**
     * Creates a {@code ChatSettings} backed by the user preferences node for
     * Viber chat settings.
     */
    public ChatSettings() {
        this.preferences = Preferences.userRoot().node(NODE);
    }

    /**
     * Returns where the most recent message of a chat is shown. Defaults to
     * {@link MessageOrder#NEWEST_ON_TOP} when no valid value is stored.
     *
     * @return the stored message order
     */
    public MessageOrder messageOrder() {
        final String stored = preferences.get(KEY_MESSAGE_ORDER, MessageOrder.NEWEST_ON_TOP.name());
        try {
            return MessageOrder.valueOf(stored);
        } catch (IllegalArgumentException x) {
            return MessageOrder.NEWEST_ON_TOP;
        }
    }

    /**
     * Stores where the most recent message of a chat is shown.
     *
     * @param messageOrder the message order
     */
    public void messageOrder(MessageOrder messageOrder) {
        preferences.put(KEY_MESSAGE_ORDER, messageOrder.name());
    }

    /**
     * Returns the pattern shown on the background of the chat canvas. Defaults
     * to {@link BackgroundPattern#VIBER_LOGO} when no valid value is stored.
     *
     * @return the stored background pattern
     */
    public BackgroundPattern backgroundPattern() {
        final String stored = preferences.get(KEY_BACKGROUND_PATTERN, BackgroundPattern.VIBER_LOGO.name());
        try {
            return BackgroundPattern.valueOf(stored);
        } catch (IllegalArgumentException x) {
            return BackgroundPattern.VIBER_LOGO;
        }
    }

    /**
     * Stores the pattern shown on the background of the chat canvas.
     *
     * @param backgroundPattern the background pattern
     */
    public void backgroundPattern(BackgroundPattern backgroundPattern) {
        preferences.put(KEY_BACKGROUND_PATTERN, backgroundPattern.name());
    }
}
