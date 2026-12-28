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

package ste.ai.viber.storyeditor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ste.fx.controls.userstory.UserStory;
import ste.fx.controls.userstory.UserStoryParseException;

import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenThrownBy;

@org.junit.jupiter.api.extension.ExtendWith(ste.ai.viber.cli.TestNameLogger.class)
class StoryFileTest {

    private static final String MARKDOWN = """
        ## US-000106 — Domain story

        ### User Story

        ```
        AS A User
        I WANT x
        SO THAT y
        ```

        #### Status
        DONE
        """;

    @TempDir
    Path dir;

    private Path storyFile(final String relative) throws IOException {
        final Path file = dir.resolve(relative);
        Files.createDirectories(file.getParent());
        return Files.writeString(file, MARKDOWN, StandardCharsets.UTF_8);
    }

    @Test
    void domain_is_derived_from_the_path() throws IOException {
        final UserStory story = StoryFile.read(storyFile("uzz/stories/ui/menu/US-000106/US-000106.md"));

        then(story.title()).isEqualTo("Domain story");
        then(story.domain()).isEqualTo("ui/menu");
    }

    @Test
    void file_outside_the_knowledge_base_has_an_empty_domain() throws IOException {
        then(StoryFile.read(storyFile("elsewhere/US-000106.md")).domain()).isEmpty();
    }

    @Test
    void written_story_is_read_back_equal() throws IOException {
        final UserStory story = StoryFile.read(storyFile("a/US-000106.md"));
        story.title("Edited");
        final Path target = dir.resolve("saved.md");

        StoryFile.write(target, story);

        then(StoryFile.read(target)).isEqualTo(story);
    }

    @Test
    void reading_something_else_fails() throws IOException {
        final Path bad = Files.writeString(dir.resolve("bad.md"), "not a story");

        thenThrownBy(() -> StoryFile.read(bad)).isInstanceOf(UserStoryParseException.class);
    }

    @Test
    void reading_a_missing_file_fails() {
        thenThrownBy(() -> StoryFile.read(dir.resolve("missing.md")))
            .isInstanceOf(NoSuchFileException.class);
    }
}
