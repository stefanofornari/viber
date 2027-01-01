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

import java.nio.file.Path;
import ste.ai.viber.util.SettingsFile;

/**
 * User settings for the MCP server connection, saved in {@code mcp.properties}
 * in the Viber configuration folder.
 */
public class McpSettings {

    static final String FILE_NAME = "mcp.properties";
    private static final String KEY_MAVEN_BUILDS = "maven.builds";

    private final SettingsFile settings;

    /** Creates the settings stored in the Viber configuration folder. */
    public McpSettings() {
        this(SettingsFile.configDir().resolve(FILE_NAME));
    }

    /**
     * Creates the settings stored in the given file.
     *
     * @param file the settings file
     */
    public McpSettings(final Path file) {
        this.settings = new SettingsFile(file);
    }

    /** @return the settings file */
    public Path file() {
        return settings.file();
    }

    /**
     * Tells whether Viber requests the grant to run Maven builds when it
     * registers with an MCP server; off by default.
     *
     * @return true if Maven builds are enabled
     */
    public boolean mavenBuilds() {
        return Boolean.parseBoolean(settings.get(KEY_MAVEN_BUILDS, "false"));
    }

    /**
     * Sets whether Viber requests the grant to run Maven builds.
     *
     * @param allowed true to request it
     */
    public void mavenBuilds(final boolean allowed) {
        settings.put(KEY_MAVEN_BUILDS, Boolean.toString(allowed));
    }
}
