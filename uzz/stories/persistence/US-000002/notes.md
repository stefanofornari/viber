# US-000002 — Notes

## Design
- `persistence.DiscussionStore` reads and writes `<base directory>/.viber/discussions/default/`: `discussion.json` (`{formatVersion: 1, chats: [{id, collapsed}]}`, canvas order) and `chats/<id>.json` (uzzo-llm `ChatJSONCodec`). Folders are created on the first save; files are written directly.
- `persistence.ChatPersistence` decides when to save. It registers a uzzo-llm `ChatListener` on each chat shown (save on message added/updated/removed, token usage, model name) and follows the canvas through the `ChatColumns` interface (`chatStates()`, `onChange`), implemented by `GUIRenderer`: new chats are saved, removed chats are deleted, and `discussion.json` is rewritten when order or collapsed state change.
- `MainAppController.initialize` restores the chats into the `Conversation` before it is rendered, then (in the next FX pulse, after rendering) collapses the ones saved collapsed, starts `ChatPersistence` and reports restore errors.

## Decisions and deviations
- **Archived is collapsed.** The canvas replaced tabs and dropped "Close and archive" (see `ui/chat-canvas/notes.md`: US-000061 "can probably be discarded"), so the state saved is the user's collapse (`collapsed` in `discussion.json`), not an archive flag. Collapse by focus mode is not saved (`ChatColumn.collapsedByUser()`). The "Archiving is saved" scenario is covered as collapsing.
- `ChatCanvas` now notifies its change listeners when a chat is collapsed or expanded.
- In a restored chat all message panes are collapsed except the first prompt (`ChatPaneController.collapseAllBut`), so a restored canvas shows what each chat was about; messages added later follow the usual rule (prompts and replies expanded).
- Forgetting a chat removes its column, so its file is deleted: no orphan files, and a forgotten chat does not come back.
- Restored chats not yet shown are never deleted, and `discussion.json` is not rewritten until all of them are on the canvas (a sync before rendering would otherwise drop them).
- Save errors are shown in a warning once until a save succeeds again, since a broken folder would otherwise raise one dialog per message. Restore errors are shown in one warning after startup.
- An unreadable `discussion.json` is reported and Viber starts empty; the next change overwrites it.
- Chat ids read from `discussion.json` must be plain names (`[A-Za-z0-9_-]+`), so a crafted id cannot read or write outside the chats folder.
- With restored chats there is no empty chat column at startup: the last restored chat is active. Continuing a restored chat with its history is the follow-up resume story.
- uzzo-llm `ChatJSONCodec` now saves null message content as empty text (an error without a message crashed it).
- Tests: `MainAppControllerTest` sets `discussionBase` to a temp folder for every controller, like `storiesRoot`, so tests never write `.viber/` into the repo. The controller wiring was written before its four UI tests, not test-first.

## Verification
- `DiscussionStoreTest` (9), `ChatPersistenceTest` (6) and four `MainAppControllerTest` scenarios (restore in order with collapsed state and usage, nothing saved, new chat and collapse saved, unreadable chat reported) pass.
- Full suite: 620 tests; the 2 `StoryLinksTest` errors (`.web-view` not found) also failed on the previous commit. They were a test timing bug, fixed: the test now waits for the message web view before querying it.
- Needs the uzzo-llm snapshot with `ChatJSONCodec`, `ChatListener` and the null-content fix installed locally.
