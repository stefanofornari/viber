package ste.ai.viber.cli;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.testfx.framework.junit5.ApplicationTest;
import org.testfx.util.WaitForAsyncUtils;
import ste.ai.viber.storyeditor.StoryEntry;

import static org.assertj.core.api.BDDAssertions.then;

@org.junit.jupiter.api.extension.ExtendWith(TestNameLogger.class)
class StoryEditorWindowTest extends ApplicationTest {

    private static final String MARKDOWN = """
        ## US-000106 — Original title

        ### User Story

        ```
        AS A User
        I WANT x
        SO THAT y
        ```

        #### Status
        TODO
        """;

    @TempDir
    Path root;

    private Path file;
    private StoryEditorWindow window;

    @Override
    public void start(final Stage stage) {
        // windows are created per test
    }

    private void open(final String markdown) throws IOException {
        file = root.resolve("uzz/stories/ui/menu/US-000106/US-000106.md");
        Files.createDirectories(file.getParent());
        Files.writeString(file, markdown, StandardCharsets.UTF_8);
        final StoryEntry entry = new StoryEntry("ui/menu", "US-000106", "Original title", file);
        final AtomicReference<StoryEditorWindow> ref = new AtomicReference<>();
        interact(() -> {
            ref.set(new StoryEditorWindow(null, entry));
            if (ref.get().error() == null) {
                ref.get().show();
            }
        });
        window = ref.get();
        WaitForAsyncUtils.waitForFxEvents();
    }

    private void requestClose() {
        Platform.runLater(() -> window.fireEvent(new WindowEvent(window, WindowEvent.WINDOW_CLOSE_REQUEST)));
        WaitForAsyncUtils.waitForFxEvents();
    }

    @Test
    void shows_the_story_with_its_domain() throws IOException {
        open(MARKDOWN);

        then(window.isShowing()).isTrue();
        then(lookup("#titleField").queryAs(TextField.class).getText()).isEqualTo("Original title");
        then(lookup("#domainField").queryAs(TextField.class).getText()).isEqualTo("ui/menu");
    }

    @Test
    void save_writes_back_to_the_same_file_and_closes() throws IOException {
        open(MARKDOWN);
        then(lookup("#saveButton").queryButton().getText()).isEqualTo("Save & Close");

        clickOn("#titleField").write(" changed");
        clickOn("#saveButton");

        then(Files.readString(file)).contains("## US-000106 — Original title changed");
        then(window.dirty()).isFalse();
        then(window.isShowing()).isFalse();
    }

    @Test
    void cancel_closes_without_saving_and_without_asking() throws IOException {
        open(MARKDOWN);

        clickOn("#titleField").write("x");
        clickOn("#cancelButton");

        then(lookup("Discard").tryQuery()).isEmpty();
        then(window.isShowing()).isFalse();
        then(Files.readString(file)).isEqualTo(MARKDOWN);
    }

    @Test
    void closing_a_clean_window_does_not_ask() throws IOException {
        open(MARKDOWN);

        requestClose();

        then(window.isShowing()).isFalse();
    }

    @Test
    void closing_with_unsaved_changes_asks_and_cancel_keeps_the_window() throws IOException {
        open(MARKDOWN);
        clickOn("#titleField").write("x");
        then(window.dirty()).isTrue();

        requestClose();
        then(lookup("Discard").tryQuery()).isPresent();
        clickOn(from(lookup(".dialog-pane")).lookup("Cancel").queryButton());

        then(window.isShowing()).isTrue();
    }

    @Test
    void discard_closes_without_saving() throws IOException {
        open(MARKDOWN);
        clickOn("#titleField").write("x");

        requestClose();
        clickOn("Discard");

        then(window.isShowing()).isFalse();
        then(Files.readString(file)).isEqualTo(MARKDOWN);
    }

    @Test
    void save_on_close_saves_and_closes() throws IOException {
        open(MARKDOWN);
        clickOn("#titleField").write("x");

        requestClose();
        clickOn(from(lookup(".dialog-pane")).lookup("Save").queryButton());

        then(window.isShowing()).isFalse();
        then(Files.readString(file)).contains("Original titlex");
    }

    @Test
    void unparseable_story_is_reported_and_not_shown() throws IOException {
        open("not a story");

        then(window.error()).isNotNull();
        then(window.isShowing()).isFalse();
    }
}
