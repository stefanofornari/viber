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
import ste.ai.viber.renderer.BackgroundPattern;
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
            java.nio.file.Files.deleteIfExists(new SoundSettings().file());
            java.nio.file.Files.deleteIfExists(new ste.ai.viber.cli.ChatSettings().file());
            java.nio.file.Files.deleteIfExists(new ste.ai.viber.cli.McpSettings().file());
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
            dialog = new SettingsDialog(null, player, settings, chatSettings, new ste.ai.viber.cli.McpSettings());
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
            dialog = new SettingsDialog(null, player, settings, chatSettings, new ste.ai.viber.cli.McpSettings());
            dialog.show();
        }).get();
        WaitForAsyncUtils.waitForFxEvents();

        then(messageOrderChoice().getValue()).isEqualTo("Newest at bottom");
    }

    @SuppressWarnings("unchecked")
    private ChoiceBox<String> messageOrderChoice() {
        return (ChoiceBox<String>) dialog.getDialogPane().lookup(".message-order-choice-box");
    }

    @Test
    void background_pattern_shows_the_viber_logo_by_default() {
        then(patternChoice().getValue()).isEqualTo(BackgroundPattern.VIBER_LOGO);
        then(patternChoice().getItems()).containsExactly(BackgroundPattern.values());
    }

    @Test
    void background_pattern_items_show_their_name_and_a_sample() {
        final BackgroundPatternCell cell = (BackgroundPatternCell) patternChoice().getCellFactory().call(null);
        interact(() -> cell.updateItem(BackgroundPattern.DENSE_DOTS, false));

        then(cell.getText()).isEqualTo("Dense dots");
        final javafx.scene.layout.Region sample = (javafx.scene.layout.Region) cell.getGraphic();
        then(sample.getStyleClass()).contains("background-pattern-sample");
        then(sample.getBackground().getImages()).hasSize(1);
        then(sample.getBackground().getImages().get(0).getImage().getUrl()).endsWith("patterns/dense-dots.png");

        interact(() -> cell.updateItem(BackgroundPattern.NONE, false));
        then(cell.getText()).isEqualTo("None");
        then(((javafx.scene.layout.Region) cell.getGraphic()).getBackground().getImages()).isEmpty();
    }

    @Test
    void apply_persists_the_selected_background_pattern() {
        interact(() -> {
            patternChoice().setValue(BackgroundPattern.GRID);
            dialog.apply();
        });

        then(dialog.backgroundPattern()).isEqualTo(BackgroundPattern.GRID);
        then(new ChatSettings().backgroundPattern()).isEqualTo(BackgroundPattern.GRID);
    }

    @Test
    void background_pattern_shows_the_stored_value() throws Exception {
        chatSettings.backgroundPattern(BackgroundPattern.NONE);
        WaitForAsyncUtils.asyncFx(() -> {
            dialog.close();
            dialog = new SettingsDialog(null, player, settings, chatSettings, new ste.ai.viber.cli.McpSettings());
            dialog.show();
        }).get();
        WaitForAsyncUtils.waitForFxEvents();

        then(patternChoice().getValue()).isEqualTo(BackgroundPattern.NONE);
    }

    @Test
    void selecting_a_background_pattern_previews_it() {
        final List<BackgroundPattern> previewed = new ArrayList<>();
        interact(() -> {
            dialog.onBackgroundPatternPreview(previewed::add);
            patternChoice().setValue(BackgroundPattern.GRID);
            patternChoice().setValue(BackgroundPattern.DOTS);
        });

        then(previewed).containsExactly(BackgroundPattern.GRID, BackgroundPattern.DOTS);
        then(new ChatSettings().backgroundPattern()).isEqualTo(BackgroundPattern.VIBER_LOGO);
    }

    @Test
    void cancelling_the_dialog_reverts_the_preview_to_the_stored_pattern() {
        final List<BackgroundPattern> previewed = new ArrayList<>();
        interact(() -> {
            dialog.onBackgroundPatternPreview(previewed::add);
            patternChoice().setValue(BackgroundPattern.GRID);
            dialog.setResult(javafx.scene.control.ButtonType.CANCEL);
            dialog.close();
        });

        then(previewed).containsExactly(BackgroundPattern.GRID, BackgroundPattern.VIBER_LOGO);
        then(new ChatSettings().backgroundPattern()).isEqualTo(BackgroundPattern.VIBER_LOGO);
    }

    @Test
    void confirming_the_dialog_keeps_the_previewed_pattern() {
        final List<BackgroundPattern> previewed = new ArrayList<>();
        interact(() -> {
            dialog.onBackgroundPatternPreview(previewed::add);
            patternChoice().setValue(BackgroundPattern.GRID);
            dialog.setResult(javafx.scene.control.ButtonType.OK);
            dialog.close();
        });

        then(previewed).containsExactly(BackgroundPattern.GRID);
    }

    @SuppressWarnings("unchecked")
    private javafx.scene.control.ComboBox<BackgroundPattern> patternChoice() {
        return (javafx.scene.control.ComboBox<BackgroundPattern>) dialog.getDialogPane().lookup(".background-pattern-choice-box");
    }

    private CheckBox mavenBuilds() {
        return (CheckBox) dialog.getDialogPane().lookup(".maven-builds-check-box");
    }

    @Test
    void maven_builds_are_shown_off_by_default() {
        then(mavenBuilds().getText()).isEqualTo("Enable Maven builds");
        then(mavenBuilds().isSelected()).isFalse();
    }

    @Test
    void apply_persists_enabling_maven_builds() {
        interact(() -> {
            mavenBuilds().setSelected(true);
            dialog.apply();
        });

        then(new ste.ai.viber.cli.McpSettings().mavenBuilds()).isTrue();
    }

    @Test
    void maven_builds_are_not_saved_without_apply() {
        interact(() -> mavenBuilds().setSelected(true));

        then(new ste.ai.viber.cli.McpSettings().mavenBuilds()).isFalse();
    }
}
