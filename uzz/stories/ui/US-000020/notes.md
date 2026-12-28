# US-000020 notes

- The New Chat square only opens an empty placeholder column (no `Chat` in the
  model yet); the model `Chat` is created by the first prompt through
  `ConversationManager`, as for the initial blank chat.
- `MainAppController.startNewChat()` resets the `ConversationManager` so the
  next prompt starts a new chat, calls `GUIRenderer.newChat()` and focuses the prompt.
- Every click adds an empty column (several can coexist). The first prompt
  goes to the active column if it is empty, otherwise a new column is added.
- `ChatCanvas.center()` scrolls to a new chat. The canvas keeps room after the
  "New Chat" square, otherwise the last chat could not be scrolled to the middle;
  `fit()` ignores that room. Breadcrumbs still use `reveal()`.
