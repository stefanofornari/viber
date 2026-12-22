package ste.ai.viber.storyeditor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import javafx.scene.Scene;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.testfx.framework.junit5.ApplicationTest;
import org.testfx.util.WaitForAsyncUtils;

import static org.assertj.core.api.BDDAssertions.then;

@org.junit.jupiter.api.extension.ExtendWith(ste.ai.viber.cli.TestNameLogger.class)
class UserStoryEditorDomainTest extends ApplicationTest {

    private static final String MARKDOWN = """
        ## US-000106 — Domain story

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
    Path dir;

    private UserStoryEditor editor;

    @Override
    public void start(final Stage stage) {
        editor = new UserStoryEditor();
        stage.setScene(new Scene(editor, 600, 400));
        stage.show();
    }

    private void fx(final Runnable action) {
        interact(action);
        WaitForAsyncUtils.waitForFxEvents();
    }

    private Path storyFile(final String relative) throws IOException {
        final Path file = dir.resolve(relative);
        Files.createDirectories(file.getParent());
        return Files.writeString(file, MARKDOWN, StandardCharsets.UTF_8);
    }

    private TextField domainField() {
        return lookup("#domainField").queryAs(TextField.class);
    }

    @Test
    void domain_is_derived_from_the_path_and_read_only() throws IOException {
        final Path file = storyFile("uzz/stories/ui/menu/US-000106/US-000106.md");

        fx(() -> editor.load(file));

        then(editor.story().domain()).isEqualTo("ui/menu");
        then(domainField().getText()).isEqualTo("ui/menu");
        then(domainField().isEditable()).isFalse();
    }

    @Test
    void single_level_domain_is_derived() throws IOException {
        final Path file = storyFile("uzz/stories/mcp/US-000106/US-000106.md");

        fx(() -> editor.load(file));

        then(editor.story().domain()).isEqualTo("mcp");
    }

    @Test
    void file_outside_the_knowledge_base_has_an_editable_empty_domain() throws IOException {
        final Path file = storyFile("elsewhere/US-000106.md");

        fx(() -> editor.load(file));

        then(editor.story().domain()).isEmpty();
        then(domainField().isEditable()).isTrue();
    }

    @Test
    void story_without_a_path_has_an_editable_empty_domain() {
        fx(() -> editor.story(new UserStory()));

        then(domainField().getText()).isEmpty();
        then(domainField().isEditable()).isTrue();
    }

    @Test
    void domain_is_not_stored_in_the_markdown() {
        final UserStory with = new UserStoryMarkdown().parse(MARKDOWN);
        final UserStory without = new UserStoryMarkdown().parse(MARKDOWN);
        with.domain("ui/menu");

        then(with.toMarkdown()).isEqualTo(without.toMarkdown());
    }
}
