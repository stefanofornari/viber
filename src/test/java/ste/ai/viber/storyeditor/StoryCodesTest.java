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
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.BDDAssertions.then;

public class StoryCodesTest {

    private final StoryCodes codes = new StoryCodes(Set.of("US-000001", "US-000007")::contains);

    @Test
    public void all_forms_resolve_to_the_same_story() {
        for (final String code : List.of("US-000007", "US-7", "us 7", "US7", "#7", "#000007", "000007")) {
            final String text = "see " + code + ".";

            then(codes.find(text)).as(code)
                .containsExactly(new StoryCodes.Match(4, 4 + code.length(), "US-000007"));
        }
    }

    @Test
    public void text_which_is_not_a_code_of_an_existing_story_is_ignored() {
        for (final String text : List.of(
            "", "US-999", "BUS-7", "BUS-000007", "abc000007", "000007abc", "3.000007", "000007.5",
            "7", "00007", "US-7x", "#7a", "US-99999999999999999999",
            "https://example.com/#7", "https://example.com/US-7")) {
            then(codes.find(text)).as(text).isEmpty();
        }
    }

    @Test
    public void codes_separated_by_punctuation_only_are_all_found() {
        for (final String text : List.of("us1,US7", "US1.US7", "#1,#7")) {
            then(codes.find(text)).as(text).extracting(StoryCodes.Match::id)
                .containsExactly("US-000001", "US-000007");
        }
    }

    @Test
    public void find_every_code_in_order() {
        then(codes.find("#1 and US-7, then US-999")).extracting(StoryCodes.Match::id)
            .containsExactly("US-000001", "US-000007");
        then(codes.find("uzz/stories/ui/US-000007/US-000007.md")).extracting(StoryCodes.Match::id)
            .containsExactly("US-000007", "US-000007");
    }
}
