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
import java.nio.file.Files;
import java.nio.file.Path;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;
import ste.ai.viber.storyeditor.StoryCatalog;
import ste.ai.viber.storyeditor.StoryEntry;
import ste.ai.viber.storyeditor.StoryFile;
import ste.fx.control.userstory.UserStory;
import ste.fx.control.userstory.UserStoryEditor;

/**
 * A window hosting a {@link UserStoryEditor} on a story of the knowledge base.
 * Save &amp; Close saves the story back to its file and closes the window; Cancel
 * closes it without saving. Closing it otherwise asks what to do with unsaved changes.
 */
class StoryEditorWindow extends Stage {

    private static final ButtonType SAVE = new ButtonType("Save", ButtonBar.ButtonData.YES);
    private static final ButtonType DISCARD = new ButtonType("Discard", ButtonBar.ButtonData.NO);

    private Path file;
    // Where a new story is created; null for an existing story
    private StoryCatalog catalog;
    // The error that occurred loading or saving the story
    private Exception error;
    // The last message shown to the user
    private String message;

    @FXML
    protected UserStoryEditor storyEditor;
    @FXML
    protected Button saveButton;
    @FXML
    protected Button cancelButton;

    // The story markdown as loaded or last saved, to tell whether there are unsaved changes
    private String saved;

    /**
     * Loads the story of the given entry; on failure {@link #error()} is set and the
     * window should not be shown.
     *
     * @param owner the owner window, may be {@code null}
     * @param entry the story to edit
     */
    StoryEditorWindow(final Stage owner, final StoryEntry entry) {
        this(owner, entry.file(), entry.label());
        try {
            final UserStory story = StoryFile.read(file);
            storyEditor.story(story);
            storyEditor.domainEditable(story.domain().isEmpty());
        } catch (final IOException | IllegalArgumentException x) {
            error = x;
        }
        saved = markdown();
    }

    /**
     * Opens an empty story with the given id; nothing is written until it is saved.
     *
     * @param owner the owner window, may be {@code null}
     * @param catalog the stories folder the story will be created in
     * @param id the id assigned to the new story
     */
    StoryEditorWindow(final Stage owner, final StoryCatalog catalog, final String id) {
        this(owner, (Path) null, id);
        this.catalog = catalog;
        final UserStory story = new UserStory();
        story.id(id);
        storyEditor.story(story);
        saved = markdown();
    }

    private StoryEditorWindow(final Stage owner, final Path file, final String title) {
        this.file = file;
        final FXMLLoader loader = new FXMLLoader(StoryEditorWindow.class.getResource("StoryEditorWindow.fxml"));
        loader.setController(this);
        try {
            final Parent root = loader.load();
            final Scene scene = new Scene(root);
            scene.getStylesheets().add(
                StoryEditorWindow.class.getResource("/ste/ai/viber/ui/viber.css").toExternalForm());
            setScene(scene);
        } catch (final IOException x) {
            throw new UncheckedIOException(x);
        }
        setTitle(title);
        if (owner != null) {
            initOwner(owner);
        }
        saveButton.setOnAction(e -> {
            if (save()) {
                close();
            }
        });
        cancelButton.setOnAction(e -> close());
        setOnCloseRequest(this::confirmClose);
    }

    /** @return the file of the story, or {@code null} for a new one not saved yet */
    Path file() {
        return file;
    }

    /** @return the error that occurred loading or saving the story, or {@code null} */
    Exception error() {
        return error;
    }

    /** @return whether the story has changes not yet saved */
    boolean dirty() {
        return !markdown().equals(saved);
    }

    private String markdown() {
        final UserStory story = storyEditor.story();
        return story == null ? "" : story.toMarkdown();
    }

    /** @return the last message shown to the user, or {@code null} */
    String message() {
        return message;
    }

    private void refuse(final String text) {
        message = text;
        final Alert alert = new Alert(Alert.AlertType.ERROR, text);
        alert.setHeaderText(null);
        alert.initOwner(this);
        alert.show();
    }

    // Returns the problem preventing the creation of the new story, or null
    private String newStoryProblem(final String domain, final String id) {
        if (domain.isBlank()) {
            return "The domain is required.";
        }
        final Path path = Path.of(domain);
        if (domain.startsWith("/") || domain.endsWith("/") || domain.contains("//")
            || domain.contains("\\") || path.isAbsolute()
            || java.util.Arrays.stream(domain.split("/")).anyMatch(s -> s.isBlank() || s.equals(".") || s.equals(".."))) {
            return "The domain is invalid: " + domain;
        }
        if (catalog.contains(id)) {
            return "The ID " + id + " is already in use.";
        }
        return null;
    }

    private boolean save() {
        final boolean creating = file == null;
        if (creating) {
            final String domain = storyEditor.story().domain().strip();
            final String id = storyEditor.story().id();
            final String problem = newStoryProblem(domain, id);
            if (problem != null) {
                refuse(problem);
                return false;
            }
            final Path target = catalog.root().resolve(domain).resolve(id).resolve(id + ".md");
            try {
                Files.createDirectories(target.getParent());
            } catch (final IOException x) {
                refuse("Cannot save the story: " + x.getMessage());
                return false;
            }
            file = target;
        }
        try {
            StoryFile.write(file, storyEditor.story());
            error = null;
        } catch (final IOException x) {
            error = x;
            if (creating) {
                file = null;
            }
            refuse("Cannot save the story: " + x.getMessage());
            return false;
        }
        if (creating) {
            storyEditor.domainEditable(false);
            catalog = null;
        }
        saved = markdown();
        return true;
    }

    private void confirmClose(final WindowEvent event) {
        if (!dirty()) {
            return;
        }
        final Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
            "The story has unsaved changes.", SAVE, DISCARD, ButtonType.CANCEL);
        alert.setHeaderText(null);
        alert.initOwner(this);
        final ButtonType choice = alert.showAndWait().orElse(ButtonType.CANCEL);
        if (choice == ButtonType.CANCEL || (choice == SAVE && !save())) {
            event.consume();
        }
    }
}
