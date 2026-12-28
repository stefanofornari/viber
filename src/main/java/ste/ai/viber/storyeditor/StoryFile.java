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
import java.nio.file.Path;
import ste.fx.controls.userstory.UserStory;
import ste.fx.controls.userstory.UserStoryMarkdown;

/**
 * Reads and writes user story files.
 */
public final class StoryFile {

    private StoryFile() {
    }

    /**
     * Reads a story. If the file is {@code uzz/stories/<domain>/<US-ID>/<US-ID>.md}
     * the story domain is derived from its path, otherwise it is empty.
     *
     * @param file the UTF-8 markdown file
     * @return the story
     * @throws IOException if the file cannot be read
     * @throws IllegalArgumentException if the content is not a user story
     */
    public static UserStory read(final Path file) throws IOException {
        final UserStory story =
            new UserStoryMarkdown().parse(Files.readString(file, StandardCharsets.UTF_8));
        story.domain(domainOf(file));
        return story;
    }

    /**
     * Writes a story as a UTF-8 markdown file.
     *
     * @param file the target file
     * @param story the story
     * @throws IOException if the file cannot be written
     */
    public static void write(final Path file, final UserStory story) throws IOException {
        Files.writeString(file, story.toMarkdown(), StandardCharsets.UTF_8);
    }

    // The domain is the folder path between "uzz/stories" and the story folder.
    private static String domainOf(final Path file) {
        final Path abs = file.toAbsolutePath().normalize();
        final String name = abs.getFileName().toString();
        final Path folder = abs.getParent();
        if (folder == null || !name.equals(folder.getFileName() + ".md")) {
            return "";
        }
        for (int i = abs.getNameCount() - 4; i >= 1; --i) {
            if (abs.getName(i - 1).toString().equals("uzz") && abs.getName(i).toString().equals("stories")) {
                return abs.subpath(i + 1, abs.getNameCount() - 2).toString().replace('\\', '/');
            }
        }
        return "";
    }
}
