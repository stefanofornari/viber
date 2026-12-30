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
import picocli.CommandLine;
import ste.ai.viber.cli.command.CLIOptions;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenThrownBy;

@org.junit.jupiter.api.extension.ExtendWith(TestNameLogger.class)
class MainCommandTest {

    @Test
    void parses_default_options() {
        CLIOptions options = parse(new String[]{"--key", "x"});

        then(options.endpoint()).isEqualTo("https://api.openai.com/v1");
        then(options.model()).isEqualTo("gpt-4o-mini");
        then(options.systemPrompt()).isEqualTo("You are a helpful assistant.");
        then(options.isEcho()).isFalse();
        then(options.isShowLog()).isFalse();
        then(options.mcp()).isNull();
    }

    @Test
    void mcp_option_accepts_a_full_http_url() {
        CLIOptions options = parse("--gui", "--mcp", "http://localhost:8990/mcp");

        then(options.mcp()).isEqualTo(URI.create("http://localhost:8990/mcp"));
    }

    @Test
    void mcp_option_accepts_a_full_https_url() {
        CLIOptions options = parse("--gui", "--mcp", "https://uzzo.local:8990/mcp");

        then(options.mcp()).isEqualTo(URI.create("https://uzzo.local:8990/mcp"));
    }

    @Test
    void mcp_option_rejects_a_value_that_is_not_a_full_http_url() {
        thenThrownBy(() -> parse("--gui", "--mcp", "localhost:8990"))
            .isInstanceOf(CommandLine.ParameterException.class)
            .hasMessageContaining("localhost:8990");
    }

    @Test
    void exit_code_is_1_for_invalid_endpoint() {
        MainCommand command = new MainCommand();
        CommandLine commandLine = new CommandLine(command);
        int exitCode = commandLine.execute("--key", "x", "--endpoint", "htppps://invalid");
        then(exitCode).isEqualTo(1);
    }

    @Test
    void project_defaults_to_the_working_directory() {
        CLIOptions options = parse("--gui");

        then(options.project()).isEqualTo(Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize());
    }

    @Test
    void project_option_accepts_an_existing_directory(@TempDir Path dir) {
        CLIOptions options = parse("--gui", "--project", dir.toString());

        then(options.project()).isEqualTo(dir.toAbsolutePath().normalize());
    }

    @Test
    void project_option_resolves_a_relative_path_against_the_start_directory() {
        CLIOptions options = parse("--project", "src/../src");

        then(options.project()).isEqualTo(Path.of(System.getProperty("user.dir"), "src").toAbsolutePath().normalize());
    }

    @Test
    void project_option_rejects_a_missing_directory(@TempDir Path dir) {
        String missing = dir.resolve("missing").toString();

        thenThrownBy(() -> parse("--gui", "--project", missing))
            .isInstanceOf(CommandLine.ParameterException.class)
            .hasMessageContaining(missing);
    }

    @Test
    void project_option_rejects_a_file(@TempDir Path dir) throws Exception {
        Path file = Files.createFile(dir.resolve("notes.txt"));

        thenThrownBy(() -> parse("--project", file.toString()))
            .isInstanceOf(CommandLine.ParameterException.class)
            .hasMessageContaining(file.toString());
    }

    @Test
    void project_option_rejects_a_missing_value() {
        thenThrownBy(() -> parse("--gui", "--project"))
            .isInstanceOf(CommandLine.ParameterException.class);
    }

    private CLIOptions parse(String... args) {
        CLIOptions options = new CLIOptions();
        new CommandLine(options).parseArgs(args);
        return options;
    }
}
