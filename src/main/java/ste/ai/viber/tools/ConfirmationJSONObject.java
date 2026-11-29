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

import java.util.List;
import ste.lazyjava.annotation.NonBlank;
import ste.uzzo.agent.tools.AskTools;

/**
 * Specialized QuestionJSONObject for confirmation questions.
 * Hardcodes options to "Yes" and "No".
 */
public class ConfirmationJSONObject extends QuestionJSONObject {

    public ConfirmationJSONObject(@NonBlank final String question) {
        super(AskTools.ASK_CONFIRMATION, question, List.of("Yes", "No"));
    }

}