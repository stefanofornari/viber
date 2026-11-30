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

import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;
import org.testfx.util.WaitForAsyncUtils;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.stage.Stage;

@org.junit.jupiter.api.extension.ExtendWith(TestNameLogger.class)
class AboutDialogTest extends ApplicationTest {

    private MainAppController controller;

    @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("MainAppWindow.fxml"));
        Parent root = loader.load();
        controller = loader.getController();
        stage.setScene(ste.ai.viber.test.FXTestSupport.styled(new Scene(root, 700, 500)));
        stage.show();
    }

    @Test
    void help_menu_contains_about_item() {
        then(controller.aboutMenuItem).isNotNull();
        then(controller.aboutMenuItem.getText()).isEqualTo("About Viber");
        then(controller.aboutMenuItem.getParentMenu().getText()).isEqualTo("Help");
    }

    @Test
    void dialog_shows_logo_name_version_and_working_directory() throws Exception {
        final AtomicReference<AboutDialog> ref = new AtomicReference<>();
        Platform.runLater(() -> ref.set(new AboutDialog(null, Path.of("/tmp/some-project"))));
        WaitForAsyncUtils.waitForFxEvents();

        final Parent content = (Parent) ref.get().getDialogPane().getContent();

        then(((ImageView) content.lookup("#aboutLogo")).getImage()).isNotNull();
        then(((Label) content.lookup("#aboutName")).getText()).isEqualTo("Viber");
        then(((Label) content.lookup("#aboutVersion")).getText()).isEqualTo("Version " + AboutDialog.version());
        then(((Label) content.lookup("#aboutWorkingDirectory")).getText())
            .isEqualTo("Working directory: " + Path.of("/tmp/some-project").toAbsolutePath());
    }

    @Test
    void dialog_uses_viber_stylesheet() throws Exception {
        final AtomicReference<AboutDialog> ref = new AtomicReference<>();
        Platform.runLater(() -> ref.set(new AboutDialog(null, Path.of("."))));
        WaitForAsyncUtils.waitForFxEvents();

        then(ref.get().getDialogPane().getStylesheets()).anyMatch(s -> s.endsWith("/ste/ai/viber/ui/viber.css"));
    }

    @Test
    void version_falls_back_to_development_outside_a_jar() {
        then(AboutDialog.version()).isEqualTo(AboutDialog.UNKNOWN_VERSION);
    }
}
