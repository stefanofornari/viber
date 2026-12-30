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
package ste.ai.viber.cli.command;

import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

import picocli.CommandLine;

/**
 * Converts the {@code --project} option value into the absolute, normalized
 * path of an existing directory. A relative value is resolved against the
 * directory Viber was started in.
 */
public class ProjectDirectoryConverter implements CommandLine.ITypeConverter<Path> {

    /**
     * Resolves the given value and checks it is an existing directory.
     *
     * @param value the option value
     * @return the absolute, normalized project directory
     * @throws CommandLine.TypeConversionException if the value is not an existing directory
     */
    @Override
    public Path convert(final String value) {
        try {
            final Path dir = Path.of(value).toAbsolutePath().normalize();
            if (Files.isDirectory(dir)) {
                return dir;
            }
            throw invalid(dir.toString());
        } catch (InvalidPathException e) {
            throw invalid(value);
        }
    }

    private CommandLine.TypeConversionException invalid(final String path) {
        return new CommandLine.TypeConversionException(
            "Invalid project directory: " + path + " (expected an existing directory)"
        );
    }
}
