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

import static org.assertj.core.api.BDDAssertions.then;

import dev.dirs.ProjectDirectories;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * Guards that the test JVM never reads or writes the user's real settings and
 * data: surefire must point the XDG directories under {@code target/}.
 */
class UserDirectoriesIsolationTest {

    private final Path target = Path.of("target").toAbsolutePath();

    @Test
    void config_directory_is_under_target_when_testing() {
        then(SettingsFile.configDir().toAbsolutePath()).startsWithRaw(target);
    }

    @Test
    void data_directory_is_under_target_when_testing() {
        then(Path.of(ProjectDirectories.from("viber", "", "viber").dataDir).toAbsolutePath()).startsWithRaw(target);
    }
}
