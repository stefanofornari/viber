# Implementation Notes

- `AgentActorBase` tracks per-`Chat` `ActiveStream` instances, captures `StreamingHandle` from context callbacks, suppresses late callbacks, flushes buffered reply and thought fragments on cancellation, handles missing or unsupported `StreamingHandle.cancel()`, and releases the waiting worker latch without adding an error message.
- `GUIRenderer` and `ConversationPaneController` expose `selectedChat()` and `isCommunicating(Chat)` so `MainAppController` resolves the selected tab's chat and only opens the undecorated modal stop confirmation dialog on `Escape` (from prompt or chat content) when that chat is communicating.
- `MainAppController` binds `Enter` in the stop confirmation dialog to confirm `"stop conversation"` and `Escape` / `"never mind"` to dismiss without stopping, cancelling only the selected chat and hiding only its activity indicator.
