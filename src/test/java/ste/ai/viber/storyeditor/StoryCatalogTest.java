package ste.ai.viber.storyeditor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.BDDAssertions.then;

@org.junit.jupiter.api.extension.ExtendWith(ste.ai.viber.cli.TestNameLogger.class)
class StoryCatalogTest {

    @TempDir
    Path root;

    private void story(final String domain, final String id, final String heading) throws IOException {
        final Path folder = root.resolve(domain).resolve(id);
        Files.createDirectories(folder);
        Files.writeString(folder.resolve(id + ".md"), heading + "\n\n### User Story\n", StandardCharsets.UTF_8);
    }

    @Test
    void lists_stories_with_domain_code_and_title_sorted_by_path() throws IOException {
        story("storyeditor", "US-000064", "## US-000064 — UserStory JavaFX Model");
        story("model", "US-000001", "## US-000001 — Core Model");

        then(new StoryCatalog(root).entries()).extracting(StoryEntry::label).containsExactly(
            "model/US-000001 - Core Model",
            "storyeditor/US-000064 - UserStory JavaFX Model");
    }

    @Test
    void nested_domains_are_shown_in_full() throws IOException {
        story("ui/prompt-actions", "US-000104", "## UI/US-000104 — Act on the Chat");

        final StoryEntry entry = new StoryCatalog(root).entries().get(0);

        then(entry.domain()).isEqualTo("ui/prompt-actions");
        then(entry.id()).isEqualTo("US-000104");
        then(entry.title()).isEqualTo("Act on the Chat");
        then(entry.label()).isEqualTo("ui/prompt-actions/US-000104 - Act on the Chat");
    }

    @Test
    void files_that_are_not_stories_are_ignored() throws IOException {
        story("ui", "US-000001", "## US-000001 — Real");
        Files.writeString(root.resolve("scope.md"), "# Scope");
        Files.writeString(root.resolve("ui/scope.md"), "# Scope");
        Files.writeString(root.resolve("ui/US-000001/notes.md"), "# Notes");

        then(new StoryCatalog(root).entries()).hasSize(1);
    }

    @Test
    void missing_root_is_reported() {
        final StoryCatalog catalog = new StoryCatalog(root.resolve("nope"));

        then(catalog.exists()).isFalse();
        then(catalog.entries()).isEmpty();
        then(new StoryCatalog(root).exists()).isTrue();
    }

    @Test
    void next_id_is_the_highest_number_plus_one() throws IOException {
        story("ui/menu", "US-000105", "## US-000105 — A");
        story("model", "US-000007", "## US-000007 — B");
        Files.createDirectories(root.resolve("empty/US-000200"));

        then(new StoryCatalog(root).nextId()).isEqualTo("US-000201");
    }

    @Test
    void next_id_of_an_empty_catalog_is_the_first() {
        then(new StoryCatalog(root).nextId()).isEqualTo("US-000001");
    }
}
