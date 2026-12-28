# US-000117 — Implementation Notes

## Design
- In ViberFX the chat panes take their full height and the `ChatCanvas` scrolls, so following and the marker live in `ChatCanvas.ChatColumn`. Each column now has a `messageOrder()`; "newest end" is the top of the column (`view.layoutY`) for newest on top and its bottom otherwise.
- `scrollToBottom`/`bottomVisible` became `scrollToNewest`/`newestVisible`. The marker shows while the newest end is out of view: at the bottom with a down arrow (`#moreBelow`, `moreBelow()`) or at the top with an up arrow (`#moreAbove`, `moreAbove()`), centered on the chat as in US-000084.
- `ChatPaneController` (used when the pane scrolls by itself, e.g. embedded) mirrors this: follows `vmin` or `vmax`, and its "New messages" indicator is top-right with an up arrow or bottom-right with a down arrow.
- `ConversationPaneController` sets the column order from its chat pane on set-up and when the renderer order changes, so the canvas and the pane always agree.
- Changing the order: a chat that was following (and is active, on the canvas) scrolls to the new newest end and keeps following; otherwise only the marker is re-evaluated.

## Trade-offs
- When content grows while the user is scrolled away, the scroll pane keeps the pixel offset (the view does not move); with newest on top the content being read shifts down by the size of the new content. Anchoring the read content was left out of scope.
- The column top includes a 12 px margin, so following at the top leaves `vvalue` slightly above 0.
