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
import java.util.prefs.Preferences;

/**
 * Persists sound settings (selected sound name, volume, mute state) using the
 * Java Preferences API so they survive application restarts.
 */
public class SoundSettings {

    private static final String NODE = "/ste/ai/viber/sound";
    private static final String KEY_SOUND_NAME = "sound.name";
    private static final String KEY_VOLUME = "volume";
    private static final String KEY_MUTED = "muted";

    private final Preferences preferences;

    /**
     * Creates a {@code SoundSettings} backed by the user preferences node
     * for Viber sound settings.
     */
    public SoundSettings() {
        this.preferences = Preferences.userRoot().node(NODE);
    }

    /**
     * Returns the configured sound name (e.g. "0001"), or {@code null} if none is set.
     *
     * @return sound name or {@code null}
     */
    public String soundName() {
        return preferences.get(KEY_SOUND_NAME, null);
    }

    /**
     * Stores the sound name.
     *
     * @param soundName the sound name, or {@code null} to clear
     */
    public void soundName(String soundName) {
        if (soundName == null) {
            preferences.remove(KEY_SOUND_NAME);
        } else {
            preferences.put(KEY_SOUND_NAME, soundName);
        }
    }

    /**
     * Returns the volume level (0–100). Defaults to 100.
     *
     * @return volume level
     */
    public int volume() {
        return preferences.getInt(KEY_VOLUME, 100);
    }

    /**
     * Stores the volume level.
     *
     * @param volume volume level from 0 to 100
     */
    public void volume(int volume) {
        preferences.putInt(KEY_VOLUME, volume);
    }

    /**
     * Returns whether sound is muted. Defaults to {@code true}.
     *
     * @return {@code true} if muted
     */
    public boolean muted() {
        return preferences.getBoolean(KEY_MUTED, true);
    }

    /**
     * Stores the mute state.
     *
     * @param muted {@code true} to mute, {@code false} to unmute
     */
    public void muted(boolean muted) {
        preferences.putBoolean(KEY_MUTED, muted);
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
