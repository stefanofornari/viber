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

package ste.ai.viber.tools;

import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenThrownBy;
import org.junit.jupiter.api.Test;

@org.junit.jupiter.api.extension.ExtendWith(ste.ai.viber.cli.TestNameLogger.class)
class ConfirmationJSONObjectTest {

    @Test
    void construction_with_question_only() {
        ConfirmationJSONObject o = new ConfirmationJSONObject("Do you agree?");

        then(o.name).isEqualTo("AskConfirmation");
        then(o.arguments).isNotNull();
        then(o.question()).isEqualTo("Do you agree?");
        then(o.choices()).containsExactly("Yes", "No");
    }

    @Test
    void choices_always_returns_yes_no() {
        ConfirmationJSONObject o = new ConfirmationJSONObject("test");

        then(o.choices()).containsExactly("Yes", "No");
    }

    @Test
    void throws_when_question_null() {
        thenThrownBy(() -> {
            new ConfirmationJSONObject((String) null);
        }).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void options_are_set_in_arguments() {
        ConfirmationJSONObject o = new ConfirmationJSONObject("test");

        then(o.arguments.has("options")).isTrue();
        then(o.arguments.get("options")).isInstanceOf(org.json.JSONArray.class);
        then(o.arguments.getJSONArray("options").toList()).containsExactly("Yes", "No");
    }
}