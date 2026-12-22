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

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.stage.Stage;
import ste.ai.viber.storyeditor.StoryCatalog;
import ste.ai.viber.storyeditor.StoryEntry;

/**
 * The form to search the user stories of the knowledge base: a text field and the
 * list of the stories as {@code <domain>/<US-ID> - <title>}.
 */
class StorySearchDialog extends Dialog<StoryEntry> {

    private final List<StoryEntry> stories;
    private final TextField searchField;
    private final ListView<StoryEntry> resultList;
    private final Label noResultsLabel;

    StorySearchDialog(final Stage owner, final StoryCatalog catalog) {
        stories = catalog.entries();

        setTitle("Edit User Story");
        setHeaderText(null);

        final FXMLLoader loader = new FXMLLoader(StorySearchDialog.class.getResource("StorySearchDialog.fxml"));
        try {
            getDialogPane().setContent(loader.load());
        } catch (final IOException x) {
            throw new UncheckedIOException(x);
        }
        final Map<String, Object> ui = loader.getNamespace();
        searchField = (TextField) ui.get("searchField");
        resultList = (ListView<StoryEntry>) ui.get("resultList");
        noResultsLabel = (Label) ui.get("noResultsLabel");

        getDialogPane().getStylesheets().add(
            StorySearchDialog.class.getResource("/ste/ai/viber/ui/viber.css").toExternalForm());
        final ButtonType open = new ButtonType("Open", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().setAll(open, ButtonType.CANCEL);
        getDialogPane().lookupButton(open).disableProperty().bind(
            resultList.getSelectionModel().selectedItemProperty().isNull());
        setResultConverter(button ->
            button == open ? resultList.getSelectionModel().getSelectedItem() : null);
        resultList.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                pick();
            }
        });
        resultList.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                pick();
            }
        });
        if (owner != null) {
            initOwner(owner);
        }
        searchField.textProperty().addListener((observable, old, text) -> showResults(text));
        showResults("");
    }

    private void pick() {
        final StoryEntry selected = resultList.getSelectionModel().getSelectedItem();
        if (selected != null) {
            setResult(selected);
        }
    }

    // Case-insensitive substring match on "<US-ID> - <title>"; the domain is not searched.
    private void showResults(final String text) {
        final String needle = text.strip().toLowerCase(Locale.ROOT);
        resultList.getItems().setAll(stories.stream()
            .filter(s -> (s.id() + " - " + s.title()).toLowerCase(Locale.ROOT).contains(needle))
            .toList());
        final boolean empty = resultList.getItems().isEmpty();
        noResultsLabel.setVisible(empty);
        noResultsLabel.setManaged(empty);
    }
}
