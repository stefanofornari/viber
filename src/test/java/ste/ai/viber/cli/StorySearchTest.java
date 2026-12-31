package ste.ai.viber.cli;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ListView;
import javafx.scene.control.Menu;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.testfx.framework.junit5.ApplicationTest;
import org.testfx.util.WaitForAsyncUtils;

import static org.assertj.core.api.BDDAssertions.then;

@org.junit.jupiter.api.extension.ExtendWith(TestNameLogger.class)
class StorySearchTest extends ApplicationTest {

    @TempDir
    Path root;

    private MainAppController controller;

    @Override
    public void start(final Stage stage) throws Exception {
        final FXMLLoader loader = new FXMLLoader(getClass().getResource("MainAppWindow.fxml"));
        final Parent content = loader.load();
        controller = loader.getController();
        stage.setScene(ste.ai.viber.test.FXTestSupport.styled(new Scene(content, 700, 500)));
        stage.show();
    }

    private void story(final String domain, final String id, final String title) throws IOException {
        final Path folder = root.resolve(domain).resolve(id);
        Files.createDirectories(folder);
        Files.writeString(folder.resolve(id + ".md"), "## " + id + " — " + title + "\n\n### User Story\n\n```\nAS A User\nI WANT x\nSO THAT y\n```\n\n#### Status\nTODO\n", StandardCharsets.UTF_8);
    }

    private void openSearch() {
        controller.storiesRoot = root;
        Platform.runLater(controller::showStorySearch);
        WaitForAsyncUtils.waitForFxEvents();
    }

    @Test
    void a_story_link_opens_the_editor_once() throws IOException {
        story("storyeditor", "US-000064", "UserStory JavaFX Model");
        controller.storiesRoot = root;

        interact(() -> controller.openLinkedStory("US-000064"));
        final var window = controller.storyEditorWindow;
        interact(() -> controller.openLinkedStory("US-000064"));

        then(window.isShowing()).isTrue();
        then(controller.storyEditorWindow).isSameAs(window);
        interact(window::close);
    }

    @Test
    void a_link_to_a_removed_story_tells_the_user() {
        controller.storiesRoot = root;

        interact(() -> controller.openLinkedStory("US-000064"));

        then(controller.storyDialog.getContentText()).contains("Cannot open US-000064");
    }

    @Test
    void uzzo_menu_sits_between_actor_and_help_with_the_story_items() {
        final Menu uzzo = controller.editStoryMenuItem.getParentMenu();

        then(uzzo.getText()).isEqualTo("Uzzo");
        then(uzzo.getItems()).extracting(i -> i.getText())
            .containsExactly("Edit User Story…", "New User Story");
        final var bar = ((javafx.scene.control.MenuBar) lookup(".menu-bar").query()).getMenus();
        then(bar).extracting(Menu::getText).containsExactly("File", "Actor", "Uzzo", "Help");
    }

    @Test
    @SuppressWarnings("unchecked")
    void search_form_lists_all_the_stories_with_an_empty_text_field() throws IOException {
        story("storyeditor", "US-000064", "UserStory JavaFX Model");
        story("ui/prompt-actions", "US-000104", "Act on the Chat");

        openSearch();

        then(lookup("#searchField").queryAs(TextField.class).getText()).isEmpty();
        then(lookup("#resultList").queryAs(ListView.class).getItems()).extracting(Object::toString)
            .containsExactly(
                "storyeditor/US-000064 - UserStory JavaFX Model",
                "ui/prompt-actions/US-000104 - Act on the Chat");
    }

    @Test
    void missing_knowledge_base_shows_a_message_and_no_search_form() {
        controller.storiesRoot = root.resolve("missing");
        Platform.runLater(controller::showStorySearch);
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.storyDialog).isNotInstanceOf(StorySearchDialog.class);
        then(controller.storyDialog.getContentText()).contains("Knowledge base not found");
        then(lookup("#searchField").tryQuery()).isEmpty();
    }

    @SuppressWarnings("unchecked")
    private java.util.List<String> results() {
        return ((ListView<Object>) lookup("#resultList").queryAs(ListView.class)).getItems()
            .stream().map(Object::toString).toList();
    }

    private void filterStories() throws IOException {
        story("ui/breadcrumbs", "US-000101", "Show the Conversation and Chat Breadcrumbs");
        story("ui/breadcrumbs", "US-000102", "Navigate the Chats with the Breadcrumbs");
        story("storyeditor", "US-000064", "UserStory JavaFX Model");
        openSearch();
    }

    @Test
    void typing_filters_the_stories_by_title_ignoring_case() throws IOException {
        filterStories();

        clickOn("#searchField").write("BREADcrumb");
        WaitForAsyncUtils.waitForFxEvents();

        then(results()).containsExactly(
            "ui/breadcrumbs/US-000101 - Show the Conversation and Chat Breadcrumbs",
            "ui/breadcrumbs/US-000102 - Navigate the Chats with the Breadcrumbs");
    }

    @Test
    void typing_a_story_code_finds_that_story() throws IOException {
        filterStories();

        clickOn("#searchField").write("US-000064");
        WaitForAsyncUtils.waitForFxEvents();

        then(results()).containsExactly("storyeditor/US-000064 - UserStory JavaFX Model");
    }

    @Test
    void the_domain_is_not_searched() throws IOException {
        filterStories();

        clickOn("#searchField").write("storyeditor");
        WaitForAsyncUtils.waitForFxEvents();

        then(results()).isEmpty();
    }

    @Test
    void clearing_the_text_lists_all_the_stories_again() throws IOException {
        filterStories();
        clickOn("#searchField").write("breadcrumb");

        interact(() -> lookup("#searchField").queryAs(TextField.class).clear());
        WaitForAsyncUtils.waitForFxEvents();

        then(results()).hasSize(3);
        then(lookup("#noResultsLabel").query().isVisible()).isFalse();
    }

    @Test
    void no_match_shows_an_empty_list_and_a_hint() throws IOException {
        filterStories();

        clickOn("#searchField").write("zzzzqqq");
        WaitForAsyncUtils.waitForFxEvents();

        then(results()).isEmpty();
        then(lookup("#noResultsLabel").query().isVisible()).isTrue();
    }

    @Test
    void double_click_opens_the_story_in_the_editor_and_closes_the_form() throws IOException {
        story("storyeditor", "US-000064", "UserStory JavaFX Model");
        openSearch();

        doubleClickOn(firstResult());
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.storyDialog.isShowing()).isFalse();
        then(controller.storyEditorWindow).isNotNull();
        then(controller.storyEditorWindow.isShowing()).isTrue();
        then(controller.storyEditorWindow.getTitle()).isEqualTo("storyeditor/US-000064 - UserStory JavaFX Model");
        interact(controller.storyEditorWindow::close);
    }

    @Test
    void open_button_is_enabled_by_a_selection_and_opens_the_story() throws IOException {
        story("storyeditor", "US-000064", "UserStory JavaFX Model");
        openSearch();
        final var open = lookup(".dialog-pane .button").match(b -> "Open".equals(((javafx.scene.control.Button) b).getText())).queryButton();
        then(open.isDisabled()).isTrue();

        clickOn(firstResult());
        then(open.isDisabled()).isFalse();
        clickOn(open);
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.storyEditorWindow.isShowing()).isTrue();
        interact(controller.storyEditorWindow::close);
    }

    @Test
    void unparseable_story_shows_an_error_and_no_editor() throws IOException {
        final Path folder = root.resolve("x/US-000001");
        Files.createDirectories(folder);
        Files.writeString(folder.resolve("US-000001.md"), "not a story");
        openSearch();

        doubleClickOn(firstResult());
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.storyEditorWindow).isNull();
        then(controller.storyDialog).isInstanceOf(javafx.scene.control.Alert.class);
        then(controller.storyDialog.getContentText()).contains("US-000001");
    }

    private javafx.scene.Node firstResult() {
        return lookup(".list-cell").match(c -> !((javafx.scene.control.ListCell<?>) c).isEmpty()).query();
    }

    private void openNewStory() {
        controller.storiesRoot = root;
        Platform.runLater(() -> controller.showNewStory());
        WaitForAsyncUtils.waitForFxEvents();
    }

    @Test
    void new_story_opens_the_editor_with_the_next_id_and_an_editable_domain() throws IOException {
        story("ui/menu", "US-000105", "Old");

        openNewStory();

        then(lookup("#idField").queryAs(TextField.class).getText()).isEqualTo("US-000106");
        then(lookup("#titleField").queryAs(TextField.class).getText()).isEmpty();
        then(lookup("#statusBox").queryComboBox().getValue()).hasToString("TODO");
        then(lookup("#domainField").queryAs(TextField.class).isEditable()).isTrue();
    }

    @Test
    void closing_the_new_story_editor_writes_nothing() throws IOException {
        story("ui/menu", "US-000105", "Old");
        openNewStory();

        Platform.runLater(() -> controller.storyEditorWindow.close());
        WaitForAsyncUtils.waitForFxEvents();

        try (var files = Files.walk(root)) {
            then(files.filter(f -> f.getFileName().toString().contains("106")).count()).isZero();
        }
    }

    @Test
    void new_story_with_a_missing_knowledge_base_shows_a_message_and_no_editor() {
        controller.storiesRoot = root.resolve("missing");
        Platform.runLater(() -> controller.showNewStory());
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.storyDialog.getContentText()).contains("Knowledge base not found");
        then(controller.storyEditorWindow).isNull();
        then(lookup("#idField").tryQuery()).isEmpty();
    }

    private void saveNewStory(final String domain) {
        openNewStory();
        if (!domain.isEmpty()) {
            clickOn("#domainField").write(domain);
        }
        clickOn("#titleField").write("My story");
        clickOn("#saveButton");
        WaitForAsyncUtils.waitForFxEvents();
    }

    private long fileCount() throws IOException {
        try (var files = Files.walk(root)) {
            return files.filter(Files::isRegularFile).count();
        }
    }

    @Test
    void saving_a_new_story_creates_it_in_a_new_domain_and_locks_the_domain() throws IOException {
        story("ui/menu", "US-000105", "Old");

        saveNewStory("ui/newarea");

        then(Files.readString(root.resolve("ui/newarea/US-000106/US-000106.md")))
            .contains("## US-000106 — My story");
        then(controller.storyEditorWindow.isShowing()).isFalse();
    }

    @Test
    void saving_a_new_story_in_an_existing_domain_uses_that_folder() throws IOException {
        story("ui/menu", "US-000105", "Old");

        saveNewStory("ui/menu");

        then(root.resolve("ui/menu/US-000106/US-000106.md")).exists();
    }

    @Test
    void a_missing_domain_is_refused_and_nothing_is_written() throws IOException {
        story("ui/menu", "US-000105", "Old");

        saveNewStory("");

        then(controller.storyEditorWindow.message()).contains("domain is required");
        then(fileCount()).isEqualTo(1);
    }

    @Test
    void an_invalid_domain_is_refused_and_nothing_is_written() throws IOException {
        story("ui/menu", "US-000105", "Old");

        saveNewStory("../outside");

        then(controller.storyEditorWindow.message()).contains("domain is invalid");
        then(fileCount()).isEqualTo(1);
    }

    @Test
    void an_id_taken_meanwhile_is_refused_and_nothing_is_written() throws IOException {
        story("ui/menu", "US-000105", "Old");
        openNewStory();
        story("model", "US-000106", "Taken");

        clickOn("#domainField").write("ui/x");
        clickOn("#saveButton");
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.storyEditorWindow.message()).contains("already in use");
        then(fileCount()).isEqualTo(2);
    }
}
