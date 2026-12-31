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
package ste.ai.viber.util;

import dev.dirs.ProjectDirectories;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;
import ste.lazyjava.safe.Safe;

/**
 * A set of key/value settings persisted as a properties file. The file is read
 * when the object is created and rewritten on every change, creating its parent
 * directories if needed. I/O errors are logged and never propagated, so a
 * missing or unreadable file simply yields default values.
 */
public class SettingsFile implements Safe {

    private static final Logger LOG = Logger.getLogger(SettingsFile.class.getName());

    private final Path file;
    private final Properties properties = new Properties();

    /**
     * Creates a {@code SettingsFile} backed by the given file.
     *
     * @param file the properties file; must not be null
     */
    public SettingsFile(final Path file) {
        requireNonNull(file, "file");
        this.file = file;
        load();
    }

    /**
     * Returns the Viber user configuration directory, following the XDG base
     * directory specification on Linux ({@code $XDG_CONFIG_HOME/viber}).
     *
     * @return the configuration directory
     */
    public static Path configDir() {
        return Path.of(ProjectDirectories.from("viber", "", "viber").configDir);
    }

    /**
     * Returns the file backing these settings.
     *
     * @return the properties file
     */
    public Path file() {
        return file;
    }

    /**
     * Returns the value stored for a key.
     *
     * @param key the key
     * @param defaultValue the value returned when the key is not stored
     * @return the stored value or {@code defaultValue}
     */
    public String get(final String key, final String defaultValue) {
        return properties.getProperty(key, defaultValue);
    }

    /**
     * Stores a value and saves the file; a {@code null} value removes the key.
     *
     * @param key the key
     * @param value the value, or {@code null} to remove it
     */
    public void put(final String key, final String value) {
        ifNull(value, () -> properties.remove(key), () -> properties.setProperty(key, value));
        save();
    }

    private void load() {
        if (!Files.isRegularFile(file)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(file)) {
            properties.load(reader);
        } catch (IOException x) {
            LOG.log(Level.WARNING, "Failed to read settings from " + file, x);
        }
    }

    private void save() {
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            try (Writer writer = Files.newBufferedWriter(file)) {
                properties.store(writer, "Viber settings");
            }
        } catch (IOException x) {
            LOG.log(Level.WARNING, "Failed to save settings to " + file, x);
        }
    }
}
