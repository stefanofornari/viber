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
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.stage.Modality;
import javafx.stage.Stage;

/**
 * The About dialog: logo, application name, version and the current working
 * directory, styled with the Viber look and feel.
 */
class AboutDialog extends Alert {

    static final String APP_NAME = "Viber";
    static final String UNKNOWN_VERSION = "development";

    AboutDialog(final Stage owner, final Path workingDirectory) {
        super(AlertType.NONE);
        Objects.requireNonNull(workingDirectory, "workingDirectory");

        setTitle("About " + APP_NAME);
        setHeaderText(null);

        final FXMLLoader loader = new FXMLLoader(AboutDialog.class.getResource("AboutDialog.fxml"));
        try {
            getDialogPane().setContent(loader.load());
        } catch (IOException x) {
            throw new UncheckedIOException(x);
        }
        final Map<String, Object> ui = loader.getNamespace();
        ((Label) ui.get("aboutName")).setText(APP_NAME);
        ((Label) ui.get("aboutVersion")).setText("Version " + version());
        ((Label) ui.get("aboutWorkingDirectory"))
            .setText("Working directory: " + workingDirectory.toAbsolutePath().normalize());
        getDialogPane().getStylesheets().add(
            AboutDialog.class.getResource("/ste/ai/viber/ui/viber.css").toExternalForm());
        getButtonTypes().setAll(ButtonType.CLOSE);

        initModality(Modality.WINDOW_MODAL);
        if (owner != null) {
            initOwner(owner);
        }
    }

    /**
     * @return the version recorded in the jar manifest, or {@link #UNKNOWN_VERSION}
     *         when not running from a packaged jar
     */
    static String version() {
        final String version = AboutDialog.class.getPackage().getImplementationVersion();
        return (version == null || version.isBlank()) ? UNKNOWN_VERSION : version;
    }
}
