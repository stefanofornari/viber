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

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.BDDAssertions.then;

import java.util.prefs.Preferences;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SoundPlayerTest {

    @BeforeEach
    void clear_sound_preferences() {
        try {
            Preferences.userRoot().node("/ste/ai/viber/sound").clear();
        } catch (Exception e) {
            // ignore - preferences cleanup is best-effort
        }
    }

    @Test
    void default_state_is_muted_with_volume_100() {
        SoundPlayer player = new SoundPlayer();

        then(player.muted()).isTrue();
        then(player.volume()).isEqualTo(100);
    }

    @Test
    void muted_control_reflects_changes() {
        SoundPlayer player = new SoundPlayer();

        player.muted(false);
        then(player.muted()).isFalse();

        player.muted(true);
        then(player.muted()).isTrue();
    }

    @Test
    void volume_control_reflects_changes() {
        SoundPlayer player = new SoundPlayer();

        player.volume(50);
        then(player.volume()).isEqualTo(50);

        player.volume(0);
        then(player.volume()).isEqualTo(0);

        player.volume(100);
        then(player.volume()).isEqualTo(100);
    }

    @Test
    void volume_outside_range_throws_illegal_argument() {
        SoundPlayer player = new SoundPlayer();

        assertThatThrownBy(() -> player.volume(-1))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> player.volume(101))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void play_with_null_name_is_no_op() {
        SoundPlayer player = new SoundPlayer();

        player.play(null);
    }

    @Test
    void play_when_muted_is_no_op() throws Exception {
        SoundPlayer player = new SoundPlayer();
        player.muted(true);

        player.play("chime");
    }

    @Test
    void play_when_already_playing_is_no_op() throws Exception {
        SoundPlayer player = new SoundPlayer();
        player.muted(false);

        player.play("chime");
        player.play("chime");

        Thread.sleep(100);
    }

    @Test
    void sound_settings_defaults() {
        SoundSettings settings = new SoundSettings();

        then(settings.soundName()).isNull();
        then(settings.volume()).isEqualTo(100);
        then(settings.muted()).isTrue();
    }

    @Test
    void sound_settings_apply_to_player() {
        SoundPlayer player = new SoundPlayer();
        SoundSettings settings = new SoundSettings();

        settings.soundName("chime");
        settings.volume(75);
        settings.muted(false);

        settings.applyTo(player);

        then(player.muted()).isFalse();
        then(player.volume()).isEqualTo(75);
    }

    @Test
    void available_returns_bundled_sound_names() {
        SoundSettings settings = new SoundSettings();

        java.util.List<String> expected = new java.util.ArrayList<>();
        for (int i = 1; i <= 42; i++) {
            expected.add(String.format("%04d", i));
        }
        expected.add("chime");
        expected.add("pop");
        expected.add("ping");
        expected.add("bell");

        then(settings.availableSounds()).containsExactlyElementsOf(expected);
    }
}
