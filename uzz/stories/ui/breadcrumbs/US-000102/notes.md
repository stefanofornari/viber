# US-000102 notes

- The `<` and `>` buttons live inside `CrumbRow`, not in the bar, because they must sit
  right before the first and right after the last visible crumb. The row keeps the index
  of the first visible crumb; each click moves it by one.
- "Keep the active crumb visible" is a pending reveal that `CrumbRow` applies at its next
  layout (so it also works before the row has a width). It is requested only when the
  active chat changes, so zooming or renaming does not move the row. It scrolls just
  enough: when the crumb of chat #1 is revealed, "Conversation" may stay hidden.
- Clicking a crumb calls the new `ChatCanvas.show(column)`: expand, end focus mode, make
  active, then scroll the canvas (after the next layout, because expanding changes the
  column positions).
- Routing the next prompt to the chosen chat is the existing active-chat routing
  (`routePromptToActiveChat`), triggered by the canvas change; no new code for that scenario.
- Tests written together with the code; run by the developer afterwards, all pass: DONE.
- When the row ends, the room left on the right is filled with earlier crumbs, so widening the
  bar shows more crumbs instead of leaving a gap.
- The `<` `>` buttons use Feather chevron icons with no padding: the default button padding
  left no room for a text label in 28 px.
