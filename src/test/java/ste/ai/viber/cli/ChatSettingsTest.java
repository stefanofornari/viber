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

import static org.assertj.core.api.BDDAssertions.then;

import dev.dirs.ProjectDirectories;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ste.ai.viber.renderer.BackgroundPattern;
import ste.ai.viber.renderer.MessageOrder;

class ChatSettingsTest {

    @TempDir
    Path dir;

    private ChatSettings settings() {
        return new ChatSettings(dir.resolve("chat.properties"));
    }

    @Test
    void default_file_is_chat_properties_in_the_xdg_config_directory() {
        then(new ChatSettings().file()).isEqualTo(
            Path.of(ProjectDirectories.from("viber", "", "viber").configDir).resolve("chat.properties")
        );
    }

    @Test
    void message_order_defaults_to_newest_on_top() {
        then(settings().messageOrder()).isEqualTo(MessageOrder.NEWEST_ON_TOP);
    }

    @Test
    void message_order_is_persisted() {
        settings().messageOrder(MessageOrder.NEWEST_AT_BOTTOM);

        then(settings().messageOrder()).isEqualTo(MessageOrder.NEWEST_AT_BOTTOM);
    }

    @Test
    void unknown_stored_value_falls_back_to_newest_on_top() throws Exception {
        Files.writeString(dir.resolve("chat.properties"), "message.order=SIDEWAYS\n");

        then(settings().messageOrder()).isEqualTo(MessageOrder.NEWEST_ON_TOP);
    }

    @Test
    void background_pattern_defaults_to_the_viber_logo() {
        then(settings().backgroundPattern()).isEqualTo(BackgroundPattern.VIBER_LOGO);
    }

    @Test
    void background_pattern_is_persisted() {
        settings().backgroundPattern(BackgroundPattern.DIAGONAL_LINES);

        then(settings().backgroundPattern()).isEqualTo(BackgroundPattern.DIAGONAL_LINES);
    }

    @Test
    void settings_are_kept_together_in_the_same_file() {
        settings().backgroundPattern(BackgroundPattern.GRID);
        settings().messageOrder(MessageOrder.NEWEST_AT_BOTTOM);

        then(settings().backgroundPattern()).isEqualTo(BackgroundPattern.GRID);
        then(settings().messageOrder()).isEqualTo(MessageOrder.NEWEST_AT_BOTTOM);
    }

    @Test
    void missing_config_directory_is_created_on_save() {
        new ChatSettings(dir.resolve("a/b/chat.properties")).backgroundPattern(BackgroundPattern.DOTS);

        then(dir.resolve("a/b/chat.properties")).exists();
    }

    @Test
    void unknown_stored_background_pattern_falls_back_to_the_viber_logo() throws Exception {
        Files.writeString(dir.resolve("chat.properties"), "background.pattern=STRIPES\n");

        then(settings().backgroundPattern()).isEqualTo(BackgroundPattern.VIBER_LOGO);
    }
}
