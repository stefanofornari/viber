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

import java.nio.file.Path;
import java.util.List;
import ste.ai.viber.util.SettingsFile;

/**
 * Persists sound settings (selected sound name, volume, mute state) in
 * {@code sound.properties} under the Viber XDG configuration directory so they
 * survive application restarts.
 */
public class SoundSettings {

    static final String FILE_NAME = "sound.properties";
    private static final String KEY_SOUND_NAME = "sound.name";
    private static final String KEY_VOLUME = "volume";
    private static final String KEY_MUTED = "muted";

    private final SettingsFile settings;

    /**
     * Creates a {@code SoundSettings} backed by {@code sound.properties} in the
     * Viber XDG configuration directory.
     */
    public SoundSettings() {
        this(SettingsFile.configDir().resolve(FILE_NAME));
    }

    /**
     * Creates a {@code SoundSettings} backed by the given file.
     *
     * @param file the properties file
     */
    public SoundSettings(final Path file) {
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
     * Returns the configured sound name (e.g. "0001"), or {@code null} if none is set.
     *
     * @return sound name or {@code null}
     */
    public String soundName() {
        return settings.get(KEY_SOUND_NAME, null);
    }

    /**
     * Stores the sound name.
     *
     * @param soundName the sound name, or {@code null} to clear
     */
    public void soundName(String soundName) {
        settings.put(KEY_SOUND_NAME, soundName);
    }

    /**
     * Returns the volume level (0–100). Defaults to 100.
     *
     * @return volume level
     */
    public int volume() {
        try {
            return Integer.parseInt(settings.get(KEY_VOLUME, "100"));
        } catch (NumberFormatException x) {
            return 100;
        }
    }

    /**
     * Stores the volume level.
     *
     * @param volume volume level from 0 to 100
     */
    public void volume(int volume) {
        settings.put(KEY_VOLUME, String.valueOf(volume));
    }

    /**
     * Returns whether sound is muted. Defaults to {@code true}.
     *
     * @return {@code true} if muted
     */
    public boolean muted() {
        return Boolean.parseBoolean(settings.get(KEY_MUTED, "true"));
    }

    /**
     * Stores the mute state.
     *
     * @param muted {@code true} to mute, {@code false} to unmute
     */
    public void muted(boolean muted) {
        settings.put(KEY_MUTED, String.valueOf(muted));
    }

    /**
     * Applies all stored settings to the given {@link SoundPlayer}.
     *
     * @param player the sound player to configure
     */
    public void applyTo(SoundPlayer player) {
        player.volume(volume());
        player.muted(muted());
    }

    /**
     * Returns the available sound names (filenames without extension) from the
     * bundled resources.
     *
     * @return list of sound names
     */
    public List<String> availableSounds() {
        List<String> sounds = new java.util.ArrayList<>();
        for (int i = 1; i <= 42; i++) {
            sounds.add(String.format("%04d", i));
        }
        sounds.add("chime");
        sounds.add("pop");
        sounds.add("ping");
        sounds.add("bell");
        return sounds;
    }
}
