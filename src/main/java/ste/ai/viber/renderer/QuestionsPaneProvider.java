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

import java.util.List;
import java.util.concurrent.CompletableFuture;
import ste.llm.chat.model.ToolInvocationMessage;

/**
 * Interface for managing questions panel interactions.
 * Allows for dependency injection and testing.
 */
public interface QuestionsPaneProvider {

    CompletableFuture<String> askQuestion(ToolInvocationMessage question);

    CompletableFuture<String> askSingleChoice(ToolInvocationMessage question);

    CompletableFuture<List<String>> askMultipleChoice(ToolInvocationMessage question);

    CompletableFuture<Boolean> askConfirmation(ToolInvocationMessage question);
}