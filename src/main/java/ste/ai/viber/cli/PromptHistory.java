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

import dev.dirs.ProjectDirectories;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONTokener;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class PromptHistory {

    private static final Logger LOG = Logger.getLogger(PromptHistory.class.getName());
    private static final int MAX_ENTRIES = 200;
    private static final String HISTORY_FILE_NAME = "prompt-history.json";

    private final Path historyFile;
    private final List<String> history = new ArrayList<>();
    private int navigationIndex = -1;

    public PromptHistory() {
        this(Paths.get(ProjectDirectories.from("viber", "", "viber").dataDir).resolve(HISTORY_FILE_NAME));
    }

    PromptHistory(Path historyFile) {
        this.historyFile = historyFile;
        try {
            Files.createDirectories(historyFile.getParent());
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Failed to create user data directory: " + historyFile.getParent(), e);
        }
        load();
    }

    Path historyFile() {
        return historyFile;
    }

    public List<String> getHistory() {
        return List.copyOf(history);
    }

    public void add(String prompt) {
        if (prompt == null || prompt.isBlank()) {
            return;
        }
        if (!history.isEmpty() && history.get(history.size() - 1).equals(prompt)) {
            return;
        }
        history.add(prompt);
        if (history.size() > MAX_ENTRIES) {
            history.remove(0);
        }
        navigationIndex = -1;
        save();
    }

    public String previous() {
        if (history.isEmpty()) {
            return null;
        }
        if (navigationIndex == -1) {
            navigationIndex = history.size() - 1;
        } else if (navigationIndex > 0) {
            navigationIndex--;
        }
        return history.get(navigationIndex);
    }

    public String next() {
        if (history.isEmpty()) {
            navigationIndex = -1;
            return "";
        }
        if (navigationIndex == -1) {
            return "";
        }
        if (navigationIndex < history.size() - 1) {
            navigationIndex++;
            return history.get(navigationIndex);
        } else {
            navigationIndex = -1;
            return "";
        }
    }

    public void resetNavigation() {
        navigationIndex = -1;
    }

    private void load() {
        if (!Files.exists(historyFile)) {
            return;
        }
        try {
            String content = Files.readString(historyFile);
            if (content.isBlank()) {
                return;
            }
            JSONArray array = new JSONArray(new JSONTokener(content));
            for (int i = 0; i < array.length(); i++) {
                Object item = array.get(i);
                if (item instanceof String s && !s.isBlank()) {
                    history.add(s);
                }
            }
            if (history.size() > MAX_ENTRIES) {
                int excess = history.size() - MAX_ENTRIES;
                for (int i = 0; i < excess; i++) {
                    history.remove(0);
                }
            }
        } catch (JSONException | IOException e) {
            LOG.log(Level.WARNING, "Failed to load prompt history from " + historyFile, e);
            history.clear();
        }
    }

    private void save() {
        try {
            JSONArray array = new JSONArray(history);
            Files.writeString(historyFile, array.toString(2));
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Failed to save prompt history to " + historyFile, e);
        }
    }
}