# Project Name: Viber — Chat Token Usage and Context Consumption
**Version:** 0.1.0

## Overall Description

Show, for each chat in the standalone ViberFX window, how many tokens the chat has consumed and how much of the model's context window is currently in use.

**Usage tracking (model side)** — builds on `stories/actor/US-000013/US-000013.md` (token usage capture), which already stores the last `TokenUsage` on `Chat`. Each chat tracks:
- *cumulative usage*: sum of input, output and total tokens of every LLM response in the chat;
- *last usage*: the `TokenUsage` of the most recent LLM response;
- *context consumption*: the input token count of the most recent LLM response (each call sends the full history, so this is the size of the context currently in use).

Values are updated every time LangChain4j reports a token usage, including intermediate responses within a tool-execution loop, not only at the end of the exchange. Responses without token usage leave the values unchanged. Updates happen on the actor's worker thread.

**Observability (UI side)** — the chat model (`ste.llm.chat.model`) stays free of JavaFX. A Viber-side, per-chat JavaFX adapter exposes the values as read-only JavaFX properties and applies every model update on the JavaFX Application Thread (`Platform.runLater`), so UI controls simply bind to them.

**Context-window limit** — the maximum input tokens is model metadata, not chat data, and is taken from a snapshot of the public LiteLLM registry `model_prices_and_context_window.json` (https://github.com/BerriAI/litellm/blob/main/model_prices_and_context_window.json), downloaded once and stored in Viber as a static classpath resource. The limit is the entry's `max_input_tokens`, matched by model name; a model not in the snapshot has an unknown limit. No network lookup at runtime; the snapshot is refreshed manually by replacing the resource.

**Display** —
- *Numeric label*: a label below the radial activity selector shows the model name passed with `--model` and the usage of the selected chat (cumulative input/output/total and context used, e.g. `ctx 42k / 128k (33%)`; `ctx 42k` when the limit is unknown). It follows the selected chat.
- *Context progress indicator*: a thin progress bar at the top of each chat container shows that chat's context consumption as a fraction of the limit. When the limit is unknown the bar is hidden. A chat with no usage yet shows an empty bar.

## In-Scope Capabilities

* **Usage tracking (model)**:
  - [ ] Accumulate cumulative input/output/total token counts per chat.
  - [ ] Keep the last response `TokenUsage` per chat (existing `Chat.tokenUsage()`).
  - [ ] Expose context consumption as the last response's input token count.
  - [ ] Update on every token usage reported by LangChain4j, including intermediate tool-loop responses.
  - [ ] Leave values unchanged when a response carries no token usage.
  - [ ] Notify listeners of usage changes without depending on JavaFX.

* **JavaFX adapter**:
  - [ ] Provide a per-chat Viber-side adapter exposing usage values as read-only JavaFX properties.
  - [ ] Apply updates on the JavaFX Application Thread regardless of the thread reporting them.

* **Context-window limit**:
  - [ ] Download the LiteLLM `model_prices_and_context_window.json` and store it as a static resource.
  - [ ] Resolve a model's limit from the resource's `max_input_tokens`, matched by model name.
  - [ ] Report "unknown" when the model is not in the resource.
  - [ ] Provide a `bin/update-context-windows` command to refresh the list from LiteLLM into the Viber data directory, used in place of the bundled resource.

* **Display**:
  - [ ] Show a usage label below the radial activity selector for the selected chat, without overlapping the existing phase indicator.
  - [ ] Show the model name passed with `--model` in the usage label.
  - [ ] Show a context-consumption progress bar at the top of each chat container.
  - [ ] Show percentage and bar only when the limit is known; show raw counts otherwise.
  - [ ] Update label and bar live while the chat is processing.

## Out-of-Scope / Future Enhancements
* Configuring the context limit per actor/model.
* LangChain4j `ModelCatalog` or other runtime/network lookup of context limits.
* Automatic (scheduled or at startup) refresh of the registry snapshot.
* Cost in currency (pricing data exists in the same registry, but is deferred).
* Persisting usage with the conversation: covered by the [chat persistence scope](../../persistence/scope.md) and `stories/persistence/US-000002/US-000002.md`.
* Usage display in ViberCLI and ViberNB.
* Warnings, colour thresholds or automatic summarization when the context is near the limit.
* Client-side token estimation for models that report no usage.
* Conversation-wide (cross-chat) totals.

## Technical Context & Infrastructure
* **Development Toolchain**: Java, JavaFX, LangChain4j, Maven, JUnit 5, TestFX, AssertJ, TDD workflow.
* **Target Systems/Platforms**: ViberFX standalone desktop application.
* **Related stories**: `stories/actor/US-000013/US-000013.md`, `stories/ui/US-000060/US-000060.md`, `stories/ui/chat/US-000077/US-000077.md`.
* **Project Reference Docs**:
  - Coding Standard: `project/coding_standard.md`
  - Development Framework: `project/development_framework.md`

### Keywords
token usage, context window, LangChain4j, TokenUsage, JavaFX properties, progress indicator, radial selector, LiteLLM
