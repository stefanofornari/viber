# Project Name: Viber — Chat Persistence (domain: persistence)
**Version:** 0.1.0

## Overall Description

Chats are saved automatically while the user works, so that the conversation is still there when Viber restarts and can be continued as if it had never stopped. This domain delivers, for the standalone ViberFX application, the storage the [chat scope](../ui/chat/scope.md) assumes for "Close and archive" (US-000061) and "Close and forget" (US-000062), and builds on the conversation model persistence of US-000002.

### Where chats are stored

Storage is per project, under the project's base directory (see the [projects scope](../project/scope.md)):

```
<base directory>/.viber/discussions/<discussion>/
```

A **discussion** is the persisted form of a conversation: the ordered set of chats shown on the canvas. Viber has one discussion per project for now, stored in the folder `default`. The `discussions/` level is there so that more discussions can be added later without changing the layout. The folder is created when the first chat is saved.

### Storage format

JSON, with one file per chat and one file for the discussion:

```
.viber/discussions/default/
  discussion.json     formatVersion, chats in canvas order: [{id, collapsed}]
  chats/<id>.json     {formatVersion, modelName, tokenUsage, messages}
```

`messages` is the array written by LangChain4j's `ChatMessageSerializer.messagesToJson`, embedded as JSON (not as a string); `tokenUsage` is the chat's `ChatTokenUsage` (input, output, total and context token counts), so the usage display shows the same values after a restart.

- Chat messages are written with LangChain4j's `ChatMessageSerializer` and read with `ChatMessageDeserializer`, so what is stored is exactly the history sent to the actor, and content containing JSON is escaped and restored by the library. Thoughts (`AiMessage.thinking`), tool requests and tool results are covered.
- Viber-only per-message data (e.g. interrupted) goes in the message `attributes` map; chat-level data (order, collapsed) goes in `discussion.json`.
- Files are written directly (no temporary file) for now.

### Where messages are serialized

Messages are serialized from the chat model, neither before nor while rendering. The chat is the single source of truth: actors, the renderer and the persistence all work on it, and the renderer and the persistence are both listeners of its changes.

- Every chat has a stable id (the `<id>` of its file) and every message has a stable id, kept as a Viber attribute on the stored LangChain4j message.
- The chat stores its history as LangChain4j messages; Viber's UI messages (prompt, reply, thought, tool invocation, tool result, error) are views of them. One LangChain4j message can give several panes (an `AiMessage` with thinking, text and tool requests gives a thought, a reply and a tool invocation pane), so a pane is linked to its message by message id and part.
- Changing or deleting content goes through the chat by id; the chat notifies its listeners, the persistence saves the chat file and the renderer updates the pane. No component changes a pane or a file directly.
- What is sent to the actor is built from the chat, so a restored, edited or trimmed chat is sent exactly as stored. Messages that are shown but must not be sent (errors, progress) are marked with a Viber attribute.

### When chats are saved

A chat is saved at every change: a new chat is created, a message is added (prompt, reply, thought, tool execution request or response), a message is completed after streaming, or the chat is collapsed or expanded. Streaming tokens are not saved one by one; a message being streamed is saved when it completes or is interrupted, with the content received so far. Chat order on the canvas is also saved. "Close and forget" deletes the chat from storage.

If a save fails, Viber keeps running, keeps the chat in memory and shows the error to the user. A failed save is never silent.

### What happens at startup

When ViberFX starts, it loads the project's `default` discussion and renders every stored chat on the canvas in its saved order, with all its messages and message types; in each restored chat every message pane is collapsed except the first prompt. Chats that were expanded are shown expanded; chats the user collapsed are shown collapsed, and expanding one shows it as a normal chat. On the canvas, collapsing replaced archiving (see `ui/chat-canvas/notes.md`), so "archived" means collapsed by the user; collapse by focus mode is not saved. When nothing is stored, Viber starts as it does today. A chat file that cannot be read is skipped and reported to the user, and the other chats still load; the unreadable file is left untouched.

### Continuing a restored chat

A restored chat behaves like a live one. A new prompt in it sends the chat's full history (prompts, replies, thoughts, tool requests and tool results, in order), followed by the new prompt, to the actor selected at that moment, as for any other chat ("The selected actor receives the current chat's existing conversation history", [UI scope](../ui/scope.md)). Chats do not remember which actor or model produced them.

This replaces the chat scope rule that finding and resuming archived conversations is out of scope: all archived chats of the project now come back at startup, collapsed. Searching or browsing them is still out of scope.

## In-Scope Capabilities
* **Storage layout**:
  - [ ] Store chats under `<base directory>/.viber/discussions/default/`
  - [ ] Create the folders on the first save
  - [ ] Save each chat's messages, all message types, in order
  - [ ] Save the chat order and whether each chat is collapsed in `discussion.json` with a `formatVersion`
  - [ ] Write each chat's messages to `chats/<id>.json` with LangChain4j's `ChatMessageSerializer` and read them back with `ChatMessageDeserializer`
  - [ ] Save the chat's model name and token usage in its chat file
* **Chat model and identity**:
  - [ ] Give each chat and each message a stable id, saved with it
  - [ ] Keep the chat as the single source of truth; renderer and persistence listen to its changes
  - [ ] Link each pane to its message id and part
  - [ ] Build the history sent to the actor from the chat, skipping messages marked as not to be sent
* **Automatic saving**:
  - [ ] Save on new chat, new message, message completion or interruption, and collapse or expand
  - [ ] Save a streamed message once it completes or is interrupted, not per token
  - [ ] Delete the chat from storage on confirmed "Close and forget"
  - [ ] Show save errors to the user and keep the chat in memory
* **Restore at startup**:
  - [ ] Restore each chat's token usage and show it in the usage display
  - [ ] Render all stored chats on the canvas in their saved order
  - [ ] Show expanded chats expanded and collapsed chats collapsed
  - [ ] In a restored chat, collapse every message pane except the first prompt
  - [ ] Start as today when nothing is stored
  - [ ] Skip and report unreadable chat files, load the rest, leave the files untouched
* **Resume**:
  - [ ] A prompt in a restored chat sends its full history plus the new prompt to the currently selected actor
  - [ ] Expanding a collapsed chat makes it a normal chat that can be continued

## Out-of-Scope / Future Enhancements
* More than one discussion per project, and choosing or naming discussions
* Searching, browsing or filtering stored or archived chats
* Remembering the actor or model of each chat
* Saving streaming state per token, or restoring a stream that was in progress
* Persistence for ViberCLI, ViberNB or the embeddable component
* Editing or deleting message content from the UI (the design above supports it; the feature is separate)
* Atomic writes (temporary file and rename)
* Migrating stored chats between format versions
* Encryption, sync or sharing of stored chats
* Adding `.viber/` to the project's `.gitignore` automatically
* Saving canvas view state (scroll, zoom, selected chat)

## Technical Context & Infrastructure
* **Development Toolchain**: Java, JavaFX, Maven, JUnit 5, TestFX, AssertJ; TDD with headless tests
* **Target Systems/Platforms**: Standalone ViberFX desktop application
* **Project Reference Docs**:
  - Coding Standard: `project/coding_standard.md`
  - Development Framework: `project/development_framework.md`
  - Related: `stories/persistence/US-000002/US-000002.md`, `stories/ui/chat/scope.md` (US-000061, US-000062), `stories/project/scope.md`

### Keywords
- persistence
- chat-storage
- discussions
- restore
- langchain4j-serializer
- token-usage
- message-identity
- resume
- archive
- viberfx
