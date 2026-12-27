# US-000113 — implementation notes

- The existing `memoryBar` placeholder in `ChatCanvas.ChatColumn`'s header became a `ProgressBar` (`id=contextBar`, style class `memory-bar` restyled in `viber.css`), driven by `ChatColumn.context(fraction, tooltip)`; a negative fraction hides it. It stays managed while hidden, so showing it never shifts the chat.
- `ConversationPaneController.setUp` binds each column to the chat's `ChatUsage` (see US-000112 notes). Listeners added on rebuilds check that the column still shows the same chat; old columns of a rebuilt conversation keep a harmless listener until the chat is forgotten.
