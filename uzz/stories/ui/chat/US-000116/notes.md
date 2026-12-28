# US-000116 — Implementation Notes

## Design
- `renderer.MessageOrder` (`NEWEST_ON_TOP`, `NEWEST_AT_BOTTOM`) is the shared renderer API.
- `ChatPaneController.messageOrder(order)` inserts new panes at the newest end; changing the order reverses the existing panes in place (same nodes, so nothing is lost, duplicated or re-rendered). Streaming keeps appending to the last pane, which stays at the newest end.
- `GUIRenderer.messageOrder(order)` stores the order for new chats and applies it to the open ones through `ConversationPaneController`. Its default is `NEWEST_AT_BOTTOM`, so embedded hosts are unaffected.
- `cli.ChatSettings` persists the choice under the `/ste/ai/viber/chat` preferences node (sibling of `/ste/ai/viber/sound`), key `message.order`. Missing or unknown values fall back to `NEWEST_ON_TOP`.
- `SettingsDialog` gets a "Message order" choice and now takes `ChatSettings` in its constructor; `MainAppController` applies the stored order at startup and after the dialog is confirmed.

## Trade-offs
- The scroll-follow logic in `ChatPaneController` still follows the bottom; it is not used by the canvas (auto-height panes) and following the newest end is handled in US-000117.
- The tests clear the real `/ste/ai/viber/chat` preferences node, as the sound tests already do for theirs.
