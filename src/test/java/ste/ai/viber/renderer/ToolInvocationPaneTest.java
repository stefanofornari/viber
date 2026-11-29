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

package ste.ai.viber.renderer;

import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;

import static org.assertj.core.api.BDDAssertions.then;

@org.junit.jupiter.api.extension.ExtendWith(ste.ai.viber.cli.TestNameLogger.class)
class ToolInvocationPaneTest extends ApplicationTest {

    @Test
    void rawContent_preservesCommasInsideQuotedArguments() {
        String raw = "AskQuestion(question=\"Since we are moving from a basic calculator to one that handles complex expressions with parentheses and operator precedence, would you prefer the implementation to use a Third-Party expression evaluation library (like exp4j or JEP) to ensure robustness, or should we implement a custom recursive descent parser from scratch for educational/minimal dependency reasons?\")";
        ToolInvocationPane pane = new ToolInvocationPane(raw);
        
        then(pane.toolName()).isEqualTo("AskQuestion");
        
        then(pane.argumentsPanel.getChildren()).hasSize(1);
        
        ArgumentChip chip = (ArgumentChip) pane.argumentsPanel.getChildren().get(0);
        then(chip.name()).isEqualTo("question");
        then(chip.value()).isEqualTo("Since we are moving from a basic calculator to one that handles complex expressions with parentheses and operator precedence, would you prefer the implementation to use a Third-Party expression evaluation library (like exp4j or JEP) to ensure robustness, or should we implement a custom recursive descent parser from scratch for educational/minimal dependency reasons?");
    }
}