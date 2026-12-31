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

import java.nio.file.Path;
import ste.ai.viber.renderer.BackgroundPattern;
import ste.ai.viber.renderer.MessageOrder;
import ste.ai.viber.util.SettingsFile;

/**
 * Persists the chat settings of the standalone application (the order of the
 * messages in the chats and the background pattern of the chat canvas) in
 * {@code chat.properties} under the Viber XDG configuration directory.
 */
public class ChatSettings {

    static final String FILE_NAME = "chat.properties";
    private static final String KEY_MESSAGE_ORDER = "message.order";
    private static final String KEY_BACKGROUND_PATTERN = "background.pattern";

    private final SettingsFile settings;

    /**
     * Creates a {@code ChatSettings} backed by {@code chat.properties} in the
     * Viber XDG configuration directory.
     */
    public ChatSettings() {
        this(SettingsFile.configDir().resolve(FILE_NAME));
    }

    /**
     * Creates a {@code ChatSettings} backed by the given file.
     *
     * @param file the properties file
     */
    public ChatSettings(final Path file) {
        this.settings = new SettingsFile(file);
    }

    /**
     * Returns the file backing these settings.
     *
     * @return the properties file
     */
    public Path file() {
        return settings.file();
    }

    /**
     * Returns where the most recent message of a chat is shown. Defaults to
     * {@link MessageOrder#NEWEST_ON_TOP} when no valid value is stored.
     *
     * @return the stored message order
     */
    public MessageOrder messageOrder() {
        try {
            return MessageOrder.valueOf(settings.get(KEY_MESSAGE_ORDER, MessageOrder.NEWEST_ON_TOP.name()));
        } catch (IllegalArgumentException x) {
            return MessageOrder.NEWEST_ON_TOP;
        }
    }

    /**
     * Stores where the most recent message of a chat is shown.
     *
     * @param messageOrder the message order
     */
    public void messageOrder(final MessageOrder messageOrder) {
        settings.put(KEY_MESSAGE_ORDER, messageOrder.name());
    }

    /**
     * Returns the pattern shown on the background of the chat canvas. Defaults
     * to {@link BackgroundPattern#VIBER_LOGO} when no valid value is stored.
     *
     * @return the stored background pattern
     */
    public BackgroundPattern backgroundPattern() {
        try {
            return BackgroundPattern.valueOf(settings.get(KEY_BACKGROUND_PATTERN, BackgroundPattern.VIBER_LOGO.name()));
        } catch (IllegalArgumentException x) {
            return BackgroundPattern.VIBER_LOGO;
        }
    }

    /**
     * Stores the pattern shown on the background of the chat canvas.
     *
     * @param backgroundPattern the background pattern
     */
    public void backgroundPattern(final BackgroundPattern backgroundPattern) {
        settings.put(KEY_BACKGROUND_PATTERN, backgroundPattern.name());
    }
}
