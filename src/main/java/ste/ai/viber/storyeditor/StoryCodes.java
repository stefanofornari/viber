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

package ste.ai.viber.storyeditor;

import java.util.List;
import java.util.function.Predicate;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

/**
 * Finds the codes of existing user stories in a text. A code is written as
 * {@code US-<n>}, {@code US <n>}, {@code US<n>} or {@code #<n>}, in any case, or
 * as a bare number of at least 6 digits.
 */
public class StoryCodes {

    /**
     * A code found in a text.
     *
     * @param start index of the first character of the code
     * @param end index after the last character of the code
     * @param id the id of the story, as {@code US-NNNNNN}
     */
    public record Match(int start, int end, String id) {
    }

    // URLs are matched first so that nothing inside them is taken as a code.
    // A code cannot be part of a longer word or of a decimal number.
    private static final Pattern CODE = Pattern.compile(
        "(?<url>\\b[a-z][a-z0-9+.-]*://\\S+)"
        + "|(?<![\\p{L}\\p{N}_])(?<![\\p{L}_]-)"
        // only a bare number can be mistaken for the decimals of the previous one
        + "(?:(?:US[- ]?|#)(?<prefixed>\\d+)|(?<!\\p{N}[.,])(?<bare>\\d{6,}))"
        + "(?![\\p{L}\\p{N}_])(?![.,]\\p{N})",
        Pattern.CASE_INSENSITIVE);

    private final Predicate<String> exists;

    /** @param exists tells whether the story with the given id exists */
    public StoryCodes(final Predicate<String> exists) {
        this.exists = exists;
    }

    /**
     * @param text the text to search
     * @return the codes of existing stories, in the order they appear
     */
    public List<Match> find(final String text) {
        return CODE.matcher(text).results()
            .filter(r -> r.group(1) == null)
            .map(this::match)
            .filter(m -> m != null && exists.test(m.id()))
            .toList();
    }

    // Returns null for a number too long to identify a story
    private Match match(final MatchResult result) {
        final String digits = result.group(2) != null ? result.group(2) : result.group(3);
        if (digits.length() > 18) {
            return null;
        }
        return new Match(result.start(), result.end(), String.format("US-%06d", Long.parseLong(digits)));
    }
}
