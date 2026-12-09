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

import java.util.logging.Logger;
import javafx.scene.media.AudioClip;

/**
 * Plays WAV notification sounds using JavaFX {@link AudioClip}.
 * <p>
 * Sounds are loaded from the classpath under {@code /sounds/<name>.wav}.
 * {@link AudioClip} has its own volume control ({@code setVolume(0.0–1.0)})
 * that works independently of system audio controls, unlike
 * {@link javax.sound.sampled.FloatControl.Type#VOLUME} which is often
 * unavailable on headless or virtual audio devices.
 * <p>
 * Playback runs asynchronously and never blocks the JavaFX Application Thread.
 * Errors loading or playing a WAV file are logged, never surfaced to the user.
 */
public class SoundPlayer {

    private static final Logger LOG = Logger.getLogger(SoundPlayer.class.getName());

    private boolean muted = true;
    private int volume = 100;
    private AudioClip playing;

    /**
     * Creates a new {@code SoundPlayer} in muted state with volume 100.
     */
    public SoundPlayer() {
    }

    /**
     * Returns whether sound playback is currently muted.
     *
     * @return {@code true} if muted, {@code false} otherwise
     */
    public boolean muted() {
        return muted;
    }

    /**
     * Sets whether sound playback is muted. When muted, {@link #play(String)} is a no-op.
     *
     * @param muted {@code true} to mute, {@code false} to unmute
     */
    public void muted(boolean muted) {
        this.muted = muted;
    }

    /**
     * Returns the current volume level (0–100).
     *
     * @return volume level
     */
    public int volume() {
        return volume;
    }

    /**
     * Sets the volume level (0–100). The value is applied to the underlying
     * {@link AudioClip} when a clip is played.
     *
     * @param volume volume level from 0 (silent) to 100 (maximum)
     * @throws IllegalArgumentException if volume is outside 0–100
     */
    public void volume(int volume) {
        if (volume < 0 || volume > 100) {
            throw new IllegalArgumentException("Volume must be between 0 and 100, was: " + volume);
        }
        this.volume = volume;
    }

    /**
     * Plays the bundled sound with the given name once, unless muted or already playing.
     * <p>
     * Playback runs asynchronously so it does not block the JavaFX
     * Application Thread. If the sound cannot be loaded or played, the error is
     * logged and the call returns without throwing.
     *
     * @param soundName the sound name (e.g. "chime"), or {@code null} to do nothing
     */
    public void play(String soundName) {
        if (muted || soundName == null) {
            return;
        }
        playClip(soundName, volume / 100.0);
    }

    /**
     * Plays the bundled sound with the given name once, ignoring mute state,
     * unless already playing.
     * <p>
     * Unlike {@link #play(String)}, this ignores the mute state and is intended
     * for manual test playback (e.g. a "Test sound" button).
     * Playback runs asynchronously and never blocks the JavaFX Application Thread.
     *
     * @param soundName the sound name (e.g. "chime"), or {@code null} to do nothing
     */
    public void playTest(String soundName) {
        playTest(soundName, volume);
    }

    /**
     * Same as {@link #playTest(String)} but at the given volume (0–100),
     * without changing the player's configured volume.
     *
     * @param soundName the sound name, or {@code null} to do nothing
     * @param volume volume level from 0 to 100
     */
    public void playTest(String soundName, int volume) {
        if (soundName == null) {
            return;
        }
        playClip(soundName, Math.max(0, Math.min(100, volume)) / 100.0);
    }

    private synchronized void playClip(String soundName, double volume) {
        try {
            playing = start(soundName, volume);
        } catch (Exception e) {
            LOG.warning("Could not play sound " + soundName + ": " + e.getMessage());
        }
    }

    /** Starts playback at the given volume (0.0–1.0); overridable for tests. */
    AudioClip start(String soundName, double volume) {
        AudioClip clip = clip(soundName);
        clip.setVolume(volume);
        clip.play();
        return clip;
    }

    private AudioClip clip(String soundName) {
        var resource = SoundPlayer.class.getResource("/sounds/" + soundName + ".wav");
        if (resource == null) {
            throw new IllegalStateException("Sound not found: /sounds/" + soundName + ".wav");
        }
        return new AudioClip(resource.toExternalForm());
    }

    /**
     * Stops whatever is currently playing.
     */
    public synchronized void stop() {
        if (playing != null) {
            playing.stop();
            playing = null;
        }
    }

    /**
     * Releases all loaded audio clips.
     */
    public void close() {
        stop();
    }
}
