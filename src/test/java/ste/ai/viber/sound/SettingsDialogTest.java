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

import java.util.ArrayList;
import java.util.List;
import java.util.prefs.Preferences;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Slider;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.scene.media.AudioClip;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;
import org.testfx.util.WaitForAsyncUtils;
import ste.ai.viber.cli.ChatSettings;
import ste.ai.viber.renderer.MessageOrder;

class SettingsDialogTest extends ApplicationTest {

    private final List<Double> volumes = new ArrayList<>();
    private SoundPlayer player;
    private SoundSettings settings;
    private ChatSettings chatSettings;
    private SettingsDialog dialog;

    @Override
    public void start(Stage stage) {
        stage.setScene(new Scene(new VBox(), 200, 100));
        stage.show();
    }

    @BeforeEach
    void setup() throws Exception {
        try {
            Preferences.userRoot().node("/ste/ai/viber/sound").clear();
            Preferences.userRoot().node("/ste/ai/viber/chat").clear();
        } catch (Exception e) {
            // best-effort cleanup
        }
        volumes.clear();
        player = new SoundPlayer() {
            @Override
            AudioClip start(String soundName, double volume) {
                volumes.add(volume);
                return null;
            }
        };
        settings = new SoundSettings();
        settings.volume(100);
        settings.muted(false);
        chatSettings = new ChatSettings();
        WaitForAsyncUtils.asyncFx(() -> {
            dialog = new SettingsDialog(null, player, settings, chatSettings);
            dialog.show();
        }).get();
        WaitForAsyncUtils.waitForFxEvents();
    }

    @Test
    void test_play_uses_slider_volume_before_confirming() {
        Slider slider = (Slider) dialog.getDialogPane().lookup(".slider");
        Button play = (Button) dialog.getDialogPane().lookup(".sound-test-button");

        interact(() -> slider.setValue(30));
        interact(play::fire);

        then(volumes).containsExactly(0.3);
        then(player.volume()).isEqualTo(100);
        then(settings.volume()).isEqualTo(100);
    }

    @Test
    void apply_sets_volume_on_player_and_settings() {
        Slider slider = (Slider) dialog.getDialogPane().lookup(".slider");

        interact(() -> {
            slider.setValue(40);
            dialog.apply();
        });

        then(player.volume()).isEqualTo(40);
        then(settings.volume()).isEqualTo(40);
    }

    @Test
    void test_play_button_disabled_when_muted() {
        CheckBox mute = (CheckBox) dialog.getDialogPane().lookup(".check-box");
        Button play = (Button) dialog.getDialogPane().lookup(".sound-test-button");

        then(play.isDisabled()).isFalse();

        interact(() -> mute.setSelected(true));
        then(play.isDisabled()).isTrue();
    }

    @Test
    void message_order_shows_newest_on_top_by_default() {
        then(messageOrderChoice().getValue()).isEqualTo("Newest on top");
        then(messageOrderChoice().getItems()).containsExactly("Newest on top", "Newest at bottom");
    }

    @Test
    void apply_persists_the_selected_message_order() {
        interact(() -> {
            messageOrderChoice().setValue("Newest at bottom");
            dialog.apply();
        });

        then(dialog.messageOrder()).isEqualTo(MessageOrder.NEWEST_AT_BOTTOM);
        then(new ChatSettings().messageOrder()).isEqualTo(MessageOrder.NEWEST_AT_BOTTOM);
    }

    @Test
    void message_order_shows_the_stored_value() throws Exception {
        chatSettings.messageOrder(MessageOrder.NEWEST_AT_BOTTOM);
        WaitForAsyncUtils.asyncFx(() -> {
            dialog.close();
            dialog = new SettingsDialog(null, player, settings, chatSettings);
            dialog.show();
        }).get();
        WaitForAsyncUtils.waitForFxEvents();

        then(messageOrderChoice().getValue()).isEqualTo("Newest at bottom");
    }

    @SuppressWarnings("unchecked")
    private ChoiceBox<String> messageOrderChoice() {
        return (ChoiceBox<String>) dialog.getDialogPane().lookup(".message-order-choice-box");
    }
}
