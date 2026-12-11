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

    private CLIOptions parse(String... args) {
        CLIOptions options = new CLIOptions();
        new CommandLine(options).parseArgs(args);
        return options;
    }
}
