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

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.net.URI;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import ste.ai.viber.Main;

/**
 * Starts another Viber, as a process of its own, on a given project. The new
 * process gets the Java command, JVM options, classpath and launch options of
 * this one.
 */
class ProjectWindowLauncher {

    private final String java;
    private final List<String> jvmOptions;
    private final String classpath;
    private final List<String> arguments;

    /**
     * @param arguments the launch options of this Viber
     */
    ProjectWindowLauncher(final List<String> arguments) {
        this(
            ProcessHandle.current().info().command()
                .orElse(Path.of(System.getProperty("java.home"), "bin", "java").toString()),
            ManagementFactory.getRuntimeMXBean().getInputArguments(),
            System.getProperty("java.class.path"),
            arguments
        );
    }

    ProjectWindowLauncher(
        final String java, final List<String> jvmOptions, final String classpath, final List<String> arguments
    ) {
        this.java = java;
        this.jvmOptions = List.copyOf(jvmOptions);
        this.classpath = classpath;
        this.arguments = List.copyOf(arguments);
    }

    /**
     * @param project the project of the new Viber
     * @param mcp the MCP server the new Viber shall connect to, or null to
     *        keep the launch options as they are
     * @return the command line of the new Viber
     */
    List<String> command(final Path project, final URI mcp) {
        final List<String> command = new ArrayList<>();
        command.add(java);
        command.addAll(jvmOptions);
        command.add("-cp");
        command.add(classpath);
        command.add(Main.class.getName());

        List<String> options = without("--project", arguments);
        if (mcp != null) {
            options = without("--mcp", options);
        }
        command.addAll(options);
        if (mcp != null) {
            command.add("--mcp");
            command.add(mcp.toString());
        }
        command.add("--project");
        command.add(project.toString());

        return command;
    }

    /**
     * Starts the new Viber; it keeps running when this one is closed.
     *
     * @param project the project of the new Viber
     * @param mcp the MCP server the new Viber shall connect to, or null
     *
     * @throws IOException if the process cannot be started
     */
    void open(final Path project, final URI mcp) throws IOException {
        // the output goes where ours goes: an unread pipe would block the new process
        new ProcessBuilder(command(project, mcp)).inheritIO().start();
    }

    // drops the option, given either as "name value" or as "name=value"
    private List<String> without(final String name, final List<String> options) {
        final List<String> kept = new ArrayList<>();
        for (int i = 0; i < options.size(); ++i) {
            final String option = options.get(i);
            if (option.equals(name)) {
                ++i;
            } else if (!option.startsWith(name + "=")) {
                kept.add(option);
            }
        }
        return kept;
    }
}
