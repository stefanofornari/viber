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

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javafx.collections.FXCollections;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.stage.Modality;
import javafx.stage.Stage;

/**
 * Settings dialog for configuring sound notification: sound selection,
 * volume level, and mute toggle. Follows the {@link ste.ai.viber.cli.AboutDialog}
 * pattern: an {@link Alert} subclass loading FXML content.
 */
public class SettingsDialog extends Alert {

    private static final Map<String, String> SOUND_LABELS = new LinkedHashMap<>();

    static {
        SOUND_LABELS.put("chime", "Gentle chime");
        SOUND_LABELS.put("pop", "Short pop");
        SOUND_LABELS.put("ping", "Crisp ping");
        SOUND_LABELS.put("bell", "Clear bell");
    }

    private final ChoiceBox<String> soundChoiceBox;
    private final Slider volumeSlider;
    private final Label volumeValueLabel;
    private final CheckBox muteCheckBox;
    private final Button playTestButton;
    private final SoundPlayer soundPlayer;
    private final SoundSettings soundSettings;

    /**
     * Creates a settings dialog owned by the given stage.
     *
     * @param owner the owning window
     * @param soundPlayer the sound player to configure
     * @param soundSettings the sound settings to read and persist
     */
    public SettingsDialog(Stage owner, SoundPlayer soundPlayer, SoundSettings soundSettings) {
        super(AlertType.NONE);
        this.soundPlayer = soundPlayer;
        this.soundSettings = soundSettings;

        setTitle("Viber Settings");
        setHeaderText(null);

        FXMLLoader loader = new FXMLLoader(getClass().getResource("SettingsDialog.fxml"));
        try {
            getDialogPane().setContent(loader.load());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        Map<String, Object> ui = loader.getNamespace();
        soundChoiceBox = (ChoiceBox<String>) ui.get("soundChoiceBox");
        volumeSlider = (Slider) ui.get("volumeSlider");
        volumeValueLabel = (Label) ui.get("volumeValueLabel");
        muteCheckBox = (CheckBox) ui.get("muteCheckBox");
        playTestButton = (Button) ui.get("playTestButton");

        getDialogPane().getStylesheets().add(
            SettingsDialog.class.getResource("/ste/ai/viber/ui/viber.css").toExternalForm());
        getDialogPane().getStylesheets().add(
            SettingsDialog.class.getResource("/ste/ai/viber/sound/sound-settings.css").toExternalForm());
        getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);

        initModality(Modality.WINDOW_MODAL);
        if (owner != null) {
            initOwner(owner);
        }

        loadSettings();
        wireControls();
    }

    private void loadSettings() {
        List<String> soundNames = soundSettings.availableSounds();
        Map<String, String> labelByName = new LinkedHashMap<>();
        for (String name : soundNames) {
            labelByName.put(SOUND_LABELS.getOrDefault(name, name), name);
        }
        soundChoiceBox.setItems(FXCollections.observableArrayList(labelByName.keySet()));
        String current = soundSettings.soundName();
        if (current != null) {
            String currentLabel = SOUND_LABELS.getOrDefault(current, current);
            soundChoiceBox.setValue(currentLabel);
        } else if (!soundChoiceBox.getItems().isEmpty()) {
            soundChoiceBox.setValue(soundChoiceBox.getItems().getFirst());
        }
        volumeSlider.setValue(soundSettings.volume());
        muteCheckBox.setSelected(soundSettings.muted());
        updateVolumeLabel();
    }

    private void wireControls() {
        volumeSlider.valueProperty().addListener((obs, oldVal, newVal) -> updateVolumeLabel());
        muteCheckBox.selectedProperty().addListener((obs, oldVal, newVal) -> updateVolumeLabel());
        soundChoiceBox.disableProperty().bind(muteCheckBox.selectedProperty());
        playTestButton.setOnAction(e -> playSelectedSound());
    }

    private void playSelectedSound() {
        String label = soundChoiceBox.getValue();
        if (label == null) {
            return;
        }
        String soundName = selectedSoundName();
        if (soundName != null) {
            soundPlayer.playTest(soundName);
        }
    }

    private void updateVolumeLabel() {
        int vol = (int) volumeSlider.getValue();
        volumeValueLabel.setText(vol + "%");
        volumeSlider.setDisable(muteCheckBox.isSelected());
    }

    /**
     * Returns the currently selected sound name (e.g. "0001").
     *
     * @return sound name or {@code null}
     */
    String selectedSoundName() {
        String label = soundChoiceBox.getValue();
        if (label == null) {
            return null;
        }
        for (Map.Entry<String, String> entry : SOUND_LABELS.entrySet()) {
            if (entry.getValue().equals(label)) {
                return entry.getKey();
            }
        }
        return label;
    }

    /**
     * Returns whether the user confirmed the dialog (clicked OK).
     *
     * @return {@code true} if confirmed
     */
    public boolean confirmed() {
        return getResult() == ButtonType.OK;
    }

    /**
     * Applies the configured settings to the sound player and persists them.
     * Should only be called when {@link #confirmed()} returns {@code true}.
     */
    public void apply() {
        String soundName = selectedSoundName();
        int volume = (int) volumeSlider.getValue();
        boolean muted = muteCheckBox.isSelected();

        soundPlayer.volume(volume);
        soundPlayer.muted(muted);

        soundSettings.soundName(soundName);
        soundSettings.volume(volume);
        soundSettings.muted(muted);
    }
}
