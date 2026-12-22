# US-000062 Implementation Notes

- Confirming forget removes the chat from the in-memory `Conversation` (`Conversation.removeChat`) and closes its column; no message is shown.
- Nothing is persisted yet, so there is no stored copy to delete; the archived-conversation criterion stays open until persistence exists.
- `GUIRenderer.forgetHandler` accepts a handler for a `Chat`; returning `true` indicates that it was discarded and allows the renderer to close that tab.
- Chat titles and their archive/forget controls share a tab graphic so the title precedes the controls; icon buttons have a fixed 18px width.
- Keep US-000062 in WIP until archived chats are also removed from persistent storage.
