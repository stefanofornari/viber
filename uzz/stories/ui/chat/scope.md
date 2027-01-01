# Feature: Viber Chat — Scrolling, Message Order, Tab Lifecycle, Conversation Interruption, Message Actions, and Story Links

## Overall Description

How a chat is shown and handled in Viber's JavaFX interface.

**Scrolling** — enable scrolling in Viber's shared JavaFX chat renderer, used by both the standalone application and host applications embedding it. Mouse-wheel input scrolls content under the pointer first; when nested message content has reached its limit, a later wheel event can scroll the outer chat. Keyboard input scrolls the focused element. In the chat canvas, each chat column shows a marker for each of its ends (newest and oldest) that lies outside the viewport; both show when both ends are out of view. Clicking a marker scrolls that end into view with a small margin; reaching the oldest end stops automatic following.

**Message order** — in the standalone ViberFX application, the user chooses the order of messages inside each chat: newest on top (default) or newest at the bottom. The option lives in the existing Settings panel (File > Settings, see [menu scope](../menu/scope.md)) and is persisted with Java Preferences alongside the sound settings (US-000098, US-000099). A change applies immediately to all open chat tabs and to new ones. Only the order of message panes within a chat changes; tab order, content, streaming and copy are unaffected. Automatic following and the "New messages" indicator are consistent with the order: they track the newest end of the chat (top or bottom). The prompt input does not move. Embedded use keeps newest at the bottom.

**Chat tab lifecycle** — each chat tab title has separate small icon buttons for closing and archiving the conversation or closing and forgetting it. Archiving retains the complete conversation in storage; archived chats are restored collapsed at the next startup and can be resumed (see [chat persistence scope](../../persistence/scope.md)). Forgetting requires confirmation and permanently discards the conversation, from memory and from storage. Searching and browsing archived conversations is outside this feature.

**Conversation interruption** — while an LLM-backed chat is communicating in the standalone ViberFX window, pressing Escape from the chat or prompt input opens a compact, undecorated modal confirmation. The user can dismiss it or stop the selected chat. Stopping is per chat, preserves partial model output, clears unanswered AskTools questions, and hides that chat's activity indicator. It prevents further model requests and tool invocations for that interaction. A tool already executing may finish, but its result must not continue the LLM interaction.

Prompt processing runs on a worker thread; UI state changes run on the JavaFX Application Thread. Cancellation must be coordinated safely across those threads and must release the worker without relying on LangChain4j's normal completion callback. LangChain4j's `StreamingHandle.cancel()` is best-effort: it is supplied through context callbacks, cancellation prevents further callbacks, and support depends on the streaming model. Viber must stop its own processing even when the handle is not yet available or the model cannot cancel upstream generation.

**Message actions** — message and tool panes show action buttons in their title, using `ActionTitledPane` (see the [component library notes](../../../library/ste-fx-controls/README.md)). The first action is Copy.
- The clipboard receives plain text: each message's `content()`, in the order received, joined with `\n`, with no role or type headers.
- A tool pane copies the invocation JSON, then the result. Before the result arrives it copies the invocation only.
- An ask-tool response pane copies the response content, not the formatted question shown on screen.
- While a response is streaming, Copy takes what has arrived so far.
- A "Copied!" tooltip confirms the action.

**Story links** — user story codes in rendered messages are shown as links; clicking one opens that story in the edit form.
- Forms matched, in any case: `US-<n>`, `US <n>`, `US<n>`, `#<n>`, and a bare number of at least 6 digits.
- The number identifies the story: `US-7`, `#7` and `000007` all mean US-000007.
- A code becomes a link only if that story exists in `uzz/stories` when the message is rendered. A story created later is linked in messages rendered after that.
- Codes inside longer words or numbers do not match (`BUS-7`, `abc123456`, `3.141592`).

## In-Scope Capabilities

* **Chat Scrolling**:
  - [ ] Vertical wheel input over the chat scrolls the chat content without requiring scrollbar operation.
  - [ ] Horizontal wheel input scrolls horizontally only when the relevant chat or message content has horizontal overflow; otherwise, it is ignored.
  - [ ] When the pointer is over scrollable content inside a message, wheel input scrolls that content first.
  - [ ] If nested message content is at its limit, it does not pass that wheel event to the outer chat. A subsequent wheel event scrolls the outer chat if it can still scroll in that direction.
  - [ ] Arrow keys scroll the focused element in the corresponding direction when it can scroll that way.
  - [ ] Page Up and Page Down scroll the focused element vertically when it can scroll.
  - [ ] When new chat content arrives while the user is scrolled away from the newest end, show a persistent “New messages” indicator at that end of the pane (bottom-right with a down arrow for newest at bottom, top-right with an up arrow for newest on top); selecting it scrolls to the newest end and resumes automatic following.
  - [ ] Apply the behavior in the shared JavaFX chat renderer, including embedded use.
  - [ ] In the chat canvas, besides the newest-end marker, each chat column shows an oldest-end marker while its oldest end (top for newest at bottom, bottom for newest on top) is outside the viewport, with the opposite arrow.
  - [ ] When both ends of a chat are out of view, both markers show, at the top and at the bottom of the visible part of the chat, centered on it.
  - [ ] Clicking the oldest-end marker scrolls the canvas so that end of the chat is in view with a small margin, and stops automatic following for that chat.
  - [ ] Markers are derived only from geometry (canvas scroll, viewport, content size, zoom); collapsed chats show none.

* **Message Order**:
  - [ ] Settings panel offers “Message order”: Newest on top / Newest at bottom.
  - [ ] The choice is persisted with Java Preferences; newest on top when nothing is saved.
  - [ ] Every chat tab in the standalone application shows message panes in the chosen order.
  - [ ] Changing the setting re-renders all open chats immediately, preserving their content.
  - [ ] New and streaming messages appear at the newest end.
  - [ ] Automatic following tracks the newest end (top or bottom) according to the order.
  - [ ] Embedded use of the renderer keeps newest at the bottom.

* **Chat Tab Lifecycle**:
  - [ ] Each chat tab title contains separate small icon buttons for “Close and archive” and “Close and forget,” using the existing AtlantaFX framework and icon set.
  - [ ] “Close and archive” closes the tab and retains the complete conversation in storage; it is restored collapsed at the next startup and can be resumed ([chat persistence scope](../../persistence/scope.md)).
  - [ ] “Close and forget” displays a confirmation warning that the conversation will be completely discarded.
  - [ ] Declining or dismissing the confirmation leaves the tab and conversation unchanged.
  - [ ] Confirming “Close and forget” closes the tab and discards the conversation from memory and deletes it from storage (every chat is auto-saved, see [chat persistence scope](../../persistence/scope.md)).
  - [ ] Confirming “Close and forget” for a previously archived conversation closes the tab and discards it from storage.

* **Conversation Interruption**:
  - [ ] In the standalone ViberFX main window, pressing Escape in the chat content or prompt input while the selected chat is communicating opens a compact, owner-modal dialog without window decorations.
  - [ ] The dialog tells the user to press Enter to stop the current chat and provides “never mind” and “stop conversation” buttons.
  - [ ] “never mind” closes the dialog without changing the interaction; Enter and “stop conversation” stop the selected chat.
  - [ ] Escape while no chat is communicating does not open the dialog.
  - [ ] Apply cancellation to all LLM-backed modes in the standalone application (LangChain4j, Scope, Story, and Code); Manual, CLI, Dev Mode, and embedded JavaFX interactions are not included.
  - [ ] Stop only the selected chat and leave other chats' active interactions unchanged.
  - [ ] Cancel the LangChain4j stream through its cancellation handle when available, without blocking the JavaFX Application Thread.
  - [ ] Stop Viber-side processing even when the cancellation handle is not yet available or the configured model does not support cancellation; upstream generation cancellation is best-effort.
  - [ ] Release the waiting worker without relying on LangChain4j's normal completion or error callback.
  - [ ] Prevent further LLM requests, new tool invocations, and streamed transcript updates for the stopped interaction, including automatic follow-up turns after tool execution.
  - [ ] Allow already-running tools to finish, but do not use their results to continue the LLM interaction or append late messages after cancellation.
  - [ ] Cancel and remove unanswered AskTools questions so the actor is no longer waiting for input.
  - [ ] Preserve partial response and thought text already received, including buffered trailing fragments; do not report user cancellation as an LLM error.
  - [ ] Hide the activity indicator for the stopped chat without changing the activity state of other chats.
* **Message Actions**:
  - [ ] Depend on the [component library](../../../library/ste-fx-controls/README.md) in place of `fx-radial-menu`.
  - [ ] Base `MessagePane` and `ToolMessagePane` on `ActionTitledPane`.
  - [ ] Show a Copy button in their title, expanded or collapsed; clicking it does not expand or collapse the pane.
  - [ ] Copy every message of the pane in the format described above.
  - [ ] Confirm the copy with a "Copied!" tooltip.

* **Story Links**:
  - [ ] Link story codes in prompts, replies, thoughts, errors, ask-tool responses and tool results.
  - [ ] Link codes in normal text, inline code and code blocks, including while a reply is streaming.
  - [ ] Leave existing links and URLs unchanged.
  - [ ] Keep the displayed text and the Copy output unchanged.
  - [ ] Open the same editor window as Uzzo > Edit User Story…; if that story is already open, bring its window to the front.
  - [ ] If the story can no longer be opened, show the same error as the menu does.
  - [ ] Let the shared renderer accept a click handler. Standalone ViberFX sets one; without it, no links appear.

## Out-of-Scope / Future Enhancements

* Story links in tool invocation arguments, the questions panel, pane titles, chat tabs, breadcrumbs, the prompt input and the CLI.
* Wiring the story editor into embedding hosts or ViberNB.
* Hover previews of a story.
* Linking other things, such as file paths or external issue trackers.

* Keyboard scrolling outside the chat renderer.
* An oldest-end marker in the standalone chat pane or in embedded use: canvas columns only.
* Reordering chat tabs, per-chat message order, and configuring the order in embedded hosts, CLI or ViberNB.
* Moving the prompt input according to the message order.
* Changes to scrollbar appearance or behavior beyond supporting wheel scrolling.
* Automatically scrolling to the newest message when the user has scrolled away from the newest end, except when the user selects the new messages indicator.
* Kinetic/inertial scrolling.
* Scrolling behavior changes to the CLI or other non-JavaFX interfaces.
* Providing an interface to search, browse or filter archived conversations (restoring and resuming them is covered by the [chat persistence scope](../../persistence/scope.md)).
* Restoring a conversation after it has been forgotten.
* Cancelling CLI, embedded JavaFX, or Dev Mode interactions.
* Forcefully interrupting arbitrary tools already executing or rolling back their side effects.
* Guaranteeing provider-side cancellation when the streaming model does not support it; Viber-side cancellation remains required.
* Building or changing `ActionTitledPane`: it belongs to the component library.
* Keeping indentation and blank lines in streamed replies and thoughts: a separate story.
* Message actions other than Copy, and copying a whole chat.
* HTML or rich text on the clipboard.
* Copy on the questions panel.
* Moving `UserStoryEditor` headers to `ActionTitledPane`.

## Technical Context & Infrastructure

* **Development Toolchain**: Java 21, JavaFX 23.0.2, CommonsFX, AtlantaFX, Maven, JUnit 5, TestFX, AssertJ, TDD-oriented workflow
* **Target Systems/Platforms**: Standalone ViberFX desktop UI (message order, chat tab lifecycle, conversation interruption); shared JavaFX chat renderer including host applications embedding it (scrolling, message actions)
* **Project Reference Docs**:
  - Component library: `uzz/library/ste-fx-controls/README.md`
  - Coding Standard: `uzz/project/coding_standard.md`
  - Development Framework: `uzz/project/development_framework.md`
  - LangChain4j `StreamingHandle`: https://docs.langchain4j.dev/apidocs/dev/langchain4j/model/chat/response/StreamingHandle.html
  - LangChain4j `TokenStream`: https://docs.langchain4j.dev/apidocs/dev/langchain4j/service/TokenStream.html
  - LangChain4j AI Services: https://docs.langchain4j.dev/tutorials/ai-services/

### Keywords
- javafx
- chat
- scrolling
- message-order
- settings
- mouse-wheel
- keyboard
- chat-tabs
- archive
- forget
- conversation-interruption
- cancellation
- message-actions
- clipboard
- story-links
