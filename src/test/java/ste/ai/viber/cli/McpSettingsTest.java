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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.BDDAssertions.then;

class McpSettingsTest {

    @TempDir
    Path dir;

    @Test
    void maven_builds_are_off_by_default() {
        then(new McpSettings(dir.resolve("mcp.properties")).mavenBuilds()).isFalse();
    }

    @Test
    void maven_builds_setting_is_saved() {
        new McpSettings(dir.resolve("mcp.properties")).mavenBuilds(true);

        then(new McpSettings(dir.resolve("mcp.properties")).mavenBuilds()).isTrue();

        new McpSettings(dir.resolve("mcp.properties")).mavenBuilds(false);

        then(new McpSettings(dir.resolve("mcp.properties")).mavenBuilds()).isFalse();
    }
}
