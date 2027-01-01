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
import java.util.function.Consumer;
import javafx.collections.FXCollections;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.stage.Modality;
import javafx.stage.Stage;
import ste.ai.viber.cli.ChatSettings;
import ste.ai.viber.cli.McpSettings;
import ste.ai.viber.renderer.BackgroundPattern;
import ste.ai.viber.renderer.MessageOrder;
import ste.lazyjava.safe.Safe;

/**
 * Settings dialog for configuring sound notification (sound selection,
 * volume level, and mute toggle) and the order of the messages in the chats. Follows the {@link ste.ai.viber.cli.AboutDialog}
 * pattern: an {@link Alert} subclass loading FXML content.
 */
public class SettingsDialog extends Alert implements Safe {

    private static final Map<String, String> SOUND_LABELS = new LinkedHashMap<>();

    static {
        SOUND_LABELS.put("chime", "Gentle chime");
        SOUND_LABELS.put("pop", "Short pop");
        SOUND_LABELS.put("ping", "Crisp ping");
        SOUND_LABELS.put("bell", "Clear bell");
        SOUND_LABELS.put("0001", "Glitchy retro synth chirp");
        SOUND_LABELS.put("0002", "Crisp digital click");
        SOUND_LABELS.put("0003", "Bubbly resonant arpeggio");
        SOUND_LABELS.put("0004", "Deep sub-bass thump");
        SOUND_LABELS.put("0005", "Metallic bell chime");
        SOUND_LABELS.put("0006", "Punchy low-end hit");
        SOUND_LABELS.put("0007", "Rising airy sweep");
        SOUND_LABELS.put("0008", "Warm filtered synth chord");
        SOUND_LABELS.put("0009", "Hollow wooden knock");
        SOUND_LABELS.put("0010", "Pitch-dropping laser zap");
        SOUND_LABELS.put("0011", "Soft marimba pluck");
        SOUND_LABELS.put("0012", "Gentle muted thud");
        SOUND_LABELS.put("0013", "Bright resonant chime");
        SOUND_LABELS.put("0014", "Bubbly synth pop");
        SOUND_LABELS.put("0015", "Short woodblock hit");
        SOUND_LABELS.put("0016", "Warm bell tap");
        SOUND_LABELS.put("0017", "Crisp percussion click");
        SOUND_LABELS.put("0018", "Mellow mallet note");
        SOUND_LABELS.put("0019", "Rising bubbly blip");
        SOUND_LABELS.put("0020", "Soft dampened pulse");
        SOUND_LABELS.put("0021", "Crisp snare crack");
        SOUND_LABELS.put("0022", "Heavy gated snare hit");
        SOUND_LABELS.put("0023", "Punchy rimshot snap");
        SOUND_LABELS.put("0024", "Short muffled percussion hit");
        SOUND_LABELS.put("0025", "Quick dry drum tap");
        SOUND_LABELS.put("0026", "Rising filtered noise burst");
        SOUND_LABELS.put("0027", "High-pitched whistle sweep");
        SOUND_LABELS.put("0028", "Distorted noise slash");
        SOUND_LABELS.put("0029", "Sharp metallic crash");
        SOUND_LABELS.put("0030", "Crisp static snap");
        SOUND_LABELS.put("0031", "Low pitch-dropping synth thud");
        SOUND_LABELS.put("0032", "Crisp transient click");
        SOUND_LABELS.put("0033", "Deep muted bass drop");
        SOUND_LABELS.put("0034", "Rising bubble pop");
        SOUND_LABELS.put("0035", "Bright rising synth sweep");
        SOUND_LABELS.put("0036", "Warbling glitchy chirp");
        SOUND_LABELS.put("0037", "High shimmering bell chime");
        SOUND_LABELS.put("0038", "Hollow resonant pluck");
        SOUND_LABELS.put("0039", "Descending wobble synth hit");
        SOUND_LABELS.put("0040", "Twangy pitch-bending blip");
        SOUND_LABELS.put("0041", "Rising pitch-sweep whistle");
        SOUND_LABELS.put("0042", "Soft resonant bell chime");
    }

    private static final Map<MessageOrder, String> MESSAGE_ORDER_LABELS = Map.of(
        MessageOrder.NEWEST_ON_TOP, "Newest on top",
        MessageOrder.NEWEST_AT_BOTTOM, "Newest at bottom"
    );

    private static final Map<BackgroundPattern, String> BACKGROUND_PATTERN_LABELS = new LinkedHashMap<>();
    static {
        BACKGROUND_PATTERN_LABELS.put(BackgroundPattern.NONE, "None");
        BACKGROUND_PATTERN_LABELS.put(BackgroundPattern.DOTS, "Dots");
        BACKGROUND_PATTERN_LABELS.put(BackgroundPattern.DENSE_DOTS, "Dense dots");
        BACKGROUND_PATTERN_LABELS.put(BackgroundPattern.GRID, "Grid");
        BACKGROUND_PATTERN_LABELS.put(BackgroundPattern.DIAGONAL_LINES, "Diagonal lines");
        BACKGROUND_PATTERN_LABELS.put(BackgroundPattern.VIBER_LOGO, "Viber logo");
    }

    private final ChoiceBox<String> soundChoiceBox;
    private final ChoiceBox<String> messageOrderChoiceBox;
    private final ComboBox<BackgroundPattern> backgroundPatternChoiceBox;
    private Consumer<BackgroundPattern> backgroundPatternPreview = pattern -> { };
    private final Slider volumeSlider;
    private final Label volumeValueLabel;
    private final CheckBox muteCheckBox;
    private final Button playTestButton;
    private final SoundPlayer soundPlayer;
    private final SoundSettings soundSettings;
    private final ChatSettings chatSettings;
    private final McpSettings mcpSettings;
    private final CheckBox mavenBuildsCheckBox;

    /**
     * Creates a settings dialog owned by the given stage.
     *
     * @param owner the owning window
     * @param soundPlayer the sound player to configure
     * @param soundSettings the sound settings to read and persist
     * @param chatSettings the chat settings to read and persist
     * @param mcpSettings the MCP settings to read and persist
     */
    public SettingsDialog(
        Stage owner, SoundPlayer soundPlayer, SoundSettings soundSettings, ChatSettings chatSettings,
        McpSettings mcpSettings
    ) {
        super(AlertType.NONE);
        this.soundPlayer = soundPlayer;
        this.soundSettings = soundSettings;
        this.chatSettings = chatSettings;
        this.mcpSettings = mcpSettings;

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
        messageOrderChoiceBox = (ChoiceBox<String>) ui.get("messageOrderChoiceBox");
        backgroundPatternChoiceBox = (ComboBox<BackgroundPattern>) ui.get("backgroundPatternChoiceBox");
        mavenBuildsCheckBox = (CheckBox) ui.get("mavenBuildsCheckBox");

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
        messageOrderChoiceBox.setItems(FXCollections.observableArrayList(
            MESSAGE_ORDER_LABELS.get(MessageOrder.NEWEST_ON_TOP),
            MESSAGE_ORDER_LABELS.get(MessageOrder.NEWEST_AT_BOTTOM)
        ));
        messageOrderChoiceBox.setValue(MESSAGE_ORDER_LABELS.get(chatSettings.messageOrder()));
        backgroundPatternChoiceBox.setItems(FXCollections.observableArrayList(BackgroundPattern.values()));
        backgroundPatternChoiceBox.setCellFactory(list -> new BackgroundPatternCell(BACKGROUND_PATTERN_LABELS));
        backgroundPatternChoiceBox.setButtonCell(new BackgroundPatternCell(BACKGROUND_PATTERN_LABELS));
        backgroundPatternChoiceBox.setValue(chatSettings.backgroundPattern());
        mavenBuildsCheckBox.setSelected(mcpSettings.mavenBuilds());
    }

    private void wireControls() {
        volumeSlider.valueProperty().addListener((obs, oldVal, newVal) -> updateVolumeLabel());
        muteCheckBox.selectedProperty().addListener((obs, oldVal, newVal) -> updateVolumeLabel());
        soundChoiceBox.disableProperty().bind(muteCheckBox.selectedProperty());
        playTestButton.disableProperty().bind(
            muteCheckBox.selectedProperty().or(soundChoiceBox.valueProperty().isNull()));
        playTestButton.setOnAction(e -> playSelectedSound());
        backgroundPatternChoiceBox.valueProperty().addListener(
            (obs, oldVal, newVal) -> safe(newVal, backgroundPatternPreview));
        // a dialog closed without OK restores the stored pattern on the previewed canvas
        // resetting the selection previews the stored pattern again, once: an unchanged value fires no event
        setOnHidden(e -> {
            if (!confirmed()) {
                backgroundPatternChoiceBox.setValue(chatSettings.backgroundPattern());
            }
        });
    }

    private void playSelectedSound() {
        String label = soundChoiceBox.getValue();
        if (label == null) {
            return;
        }
        String soundName = selectedSoundName();
        if (soundName != null) {
            soundPlayer.playTest(soundName, (int) volumeSlider.getValue());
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
     * Returns the message order currently selected in the dialog.
     *
     * @return the selected message order
     */
    public MessageOrder messageOrder() {
        for (Map.Entry<MessageOrder, String> entry : MESSAGE_ORDER_LABELS.entrySet()) {
            if (entry.getValue().equals(messageOrderChoiceBox.getValue())) {
                return entry.getKey();
            }
        }
        return chatSettings.messageOrder();
    }

    /**
     * Returns the background pattern of the chat canvas currently selected in
     * the dialog.
     *
     * @return the selected background pattern
     */
    public BackgroundPattern backgroundPattern() {
        final BackgroundPattern selected = backgroundPatternChoiceBox.getValue();
        return (selected == null) ? chatSettings.backgroundPattern() : selected;
    }

    /**
     * Sets what to call when the user selects a background pattern, so it
     * can be previewed before the dialog is confirmed. When the dialog is
     * closed without confirming, it is called again with the stored pattern.
     *
     * @param preview the action receiving the pattern to show, never null
     */
    public void onBackgroundPatternPreview(final Consumer<BackgroundPattern> preview) {
        requireNonNull(preview, "preview");
        backgroundPatternPreview = preview;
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
     * Applies the configured settings to the sound player and persists them,
     * including the message order, the background pattern and whether Maven
     * builds are allowed.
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
        chatSettings.messageOrder(messageOrder());
        chatSettings.backgroundPattern(backgroundPattern());
        mcpSettings.mavenBuilds(mavenBuildsCheckBox.isSelected());
    }
}
