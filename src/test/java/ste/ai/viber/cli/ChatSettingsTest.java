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

import java.util.prefs.Preferences;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ste.ai.viber.renderer.MessageOrder;

class ChatSettingsTest {

    @BeforeEach
    void setup() throws Exception {
        Preferences.userRoot().node(ChatSettings.NODE).clear();
    }

    @Test
    void message_order_defaults_to_newest_on_top() {
        then(new ChatSettings().messageOrder()).isEqualTo(MessageOrder.NEWEST_ON_TOP);
    }

    @Test
    void message_order_is_persisted() {
        new ChatSettings().messageOrder(MessageOrder.NEWEST_AT_BOTTOM);

        then(new ChatSettings().messageOrder()).isEqualTo(MessageOrder.NEWEST_AT_BOTTOM);
    }

    @Test
    void unknown_stored_value_falls_back_to_newest_on_top() {
        Preferences.userRoot().node(ChatSettings.NODE).put("message.order", "SIDEWAYS");

        then(new ChatSettings().messageOrder()).isEqualTo(MessageOrder.NEWEST_ON_TOP);
    }

    @Test
    void background_pattern_defaults_to_the_viber_logo() {
        then(new ChatSettings().backgroundPattern()).isEqualTo(ste.ai.viber.renderer.BackgroundPattern.VIBER_LOGO);
    }

    @Test
    void background_pattern_is_persisted() {
        new ChatSettings().backgroundPattern(ste.ai.viber.renderer.BackgroundPattern.DIAGONAL_LINES);

        then(new ChatSettings().backgroundPattern()).isEqualTo(ste.ai.viber.renderer.BackgroundPattern.DIAGONAL_LINES);
    }

    @Test
    void unknown_stored_background_pattern_falls_back_to_the_viber_logo() {
        Preferences.userRoot().node(ChatSettings.NODE).put("background.pattern", "STRIPES");

        then(new ChatSettings().backgroundPattern()).isEqualTo(ste.ai.viber.renderer.BackgroundPattern.VIBER_LOGO);
    }
}
