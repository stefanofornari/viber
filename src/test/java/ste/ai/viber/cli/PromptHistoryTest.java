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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.BDDAssertions.then;

class PromptHistoryTest {

    @TempDir
    Path tmpDir;

    private PromptHistory createHistory(Path customDir) {
        Path file = customDir.resolve("prompt-history.json");
        return new PromptHistory(file);
    }

    @Test
    void load_from_valid_json_file() throws Exception {
        Path file = tmpDir.resolve("prompt-history.json");
        Files.writeString(file, "[\"prompt 1\", \"prompt 2\"]");

        PromptHistory history = createHistory(tmpDir);

        then(history.getHistory()).containsExactly("prompt 1", "prompt 2");
    }

    @Test
    void save_to_json_file() throws Exception {
        PromptHistory history = createHistory(tmpDir);
        history.add("hello world");

        Path file = tmpDir.resolve("prompt-history.json");
        String content = Files.readString(file);

        then(content).contains("hello world");
    }

    @Test
    void missing_file_starts_with_empty_history() {
        PromptHistory history = createHistory(tmpDir);

        then(history.getHistory()).isEmpty();
    }

    @Test
    void corrupt_file_starts_with_empty_history() throws Exception {
        Path file = tmpDir.resolve("prompt-history.json");
        Files.writeString(file, "not valid json");

        PromptHistory history = createHistory(tmpDir);

        then(history.getHistory()).isEmpty();
    }

    @Test
    void add_prompt_adds_to_history() {
        PromptHistory history = createHistory(tmpDir);
        history.add("hello");

        then(history.getHistory()).containsExactly("hello");
    }

    @Test
    void blank_prompt_not_added() {
        PromptHistory history = createHistory(tmpDir);
        history.add("previous");
        history.add("   ");
        history.add("");

        then(history.getHistory()).containsExactly("previous");
    }

    @Test
    void duplicate_consecutive_prompt_not_added() {
        PromptHistory history = createHistory(tmpDir);
        history.add("hello");
        history.add("hello");

        then(history.getHistory()).containsExactly("hello");
    }

    @Test
    void non_consecutive_duplicate_allowed() {
        PromptHistory history = createHistory(tmpDir);
        history.add("hello");
        history.add("world");
        history.add("hello");

        then(history.getHistory()).containsExactly("hello", "world", "hello");
    }

    @Test
    void multi_line_prompt_stored_as_single_entry() {
        PromptHistory history = createHistory(tmpDir);
        String multiLine = "line 1\nline 2\nline 3";
        history.add(multiLine);

        then(history.getHistory()).containsExactly(multiLine);
    }

    @Test
    void history_limit_enforced_fifo() {
        PromptHistory history = createHistory(tmpDir);
        for (int i = 1; i <= 200; i++) {
            history.add(String.valueOf(i));
        }
        history.add("201");

        List<String> result = history.getHistory();
        then(result).hasSize(200);
        then(result.get(0)).isEqualTo("2");
        then(result.get(199)).isEqualTo("201");
    }

    @Test
    void history_shared_across_tabs() {
        PromptHistory history = createHistory(tmpDir);
        history.add("shared");

        // Simulate tab A
        List<String> tabA = history.getHistory();
        // Simulate tab B
        List<String> tabB = history.getHistory();

        then(tabA).containsExactly("shared");
        then(tabB).containsExactly("shared");

        history.add("from tab B");

        then(history.getHistory()).containsExactly("shared", "from tab B");
    }

    @Test
    void previous_returns_null_when_empty() {
        PromptHistory history = createHistory(tmpDir);

        then(history.previous()).isNull();
    }

    @Test
    void previous_returns_newest_first() {
        PromptHistory history = createHistory(tmpDir);
        history.add("first");
        history.add("second");
        history.add("third");

        then(history.previous()).isEqualTo("third");
        then(history.previous()).isEqualTo("second");
        then(history.previous()).isEqualTo("first");
        then(history.previous()).isEqualTo("first"); // stays at oldest
    }

    @Test
    void next_returns_newer_then_empty() {
        PromptHistory history = createHistory(tmpDir);
        history.add("first");
        history.add("second");
        history.add("third");

        history.previous(); // third
        history.previous(); // second

        then(history.next()).isEqualTo("third");
        then(history.next()).isEqualTo(""); // past the end
        then(history.next()).isEqualTo(""); // stays empty
    }

    @Test
    void next_from_empty_returns_empty() {
        PromptHistory history = createHistory(tmpDir);

        then(history.next()).isEqualTo("");
    }

    @Test
    void reset_navigation_clears_position() {
        PromptHistory history = createHistory(tmpDir);
        history.add("first");
        history.add("second");

        history.previous(); // second
        history.resetNavigation();

        then(history.previous()).isEqualTo("second"); // starts from newest again
    }
}