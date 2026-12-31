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

import static org.assertj.core.api.BDDAssertions.then;

import dev.dirs.ProjectDirectories;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SoundSettingsTest {

    @TempDir
    Path dir;

    private SoundSettings settings() {
        return new SoundSettings(dir.resolve("sound.properties"));
    }

    @Test
    void default_file_is_sound_properties_in_the_xdg_config_directory() {
        then(new SoundSettings().file()).isEqualTo(
            Path.of(ProjectDirectories.from("viber", "", "viber").configDir).resolve("sound.properties")
        );
    }

    @Test
    void defaults_are_muted_volume_100_and_no_sound() {
        then(settings().muted()).isTrue();
        then(settings().volume()).isEqualTo(100);
        then(settings().soundName()).isNull();
    }

    @Test
    void settings_are_persisted() {
        settings().soundName("0007");
        settings().volume(42);
        settings().muted(false);

        then(settings().soundName()).isEqualTo("0007");
        then(settings().volume()).isEqualTo(42);
        then(settings().muted()).isFalse();
    }

    @Test
    void sound_name_can_be_cleared() {
        settings().soundName("0007");
        settings().soundName(null);

        then(settings().soundName()).isNull();
    }

    @Test
    void invalid_stored_volume_falls_back_to_100() throws Exception {
        java.nio.file.Files.writeString(dir.resolve("sound.properties"), "volume=loud\n");

        then(settings().volume()).isEqualTo(100);
    }
}
