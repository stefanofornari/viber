# Chat canvas: notes

Chat management moves from tabs to a canvas of chat columns. The rest of the
application does not change.

Mockup: screen "C · Viber chat canvas" in
https://claude.ai/artifact/2EE1dckE4JvdzHgQatim9p

## Decisions on existing stories

| Story | Decision |
|---|---|
| US-000001 | `Chat` gets a title, nothing else for now. A chat may start empty. |
| US-000014, 018, 020, 042, 043, 084 | Accepted: columns replace tabs. |
| US-000061 | Can probably be discarded. |
| US-000062 | Unchanged: forget asks for confirmation. |
| US-000077, 078, 079 | Activity indicator goes in the column header. |
| US-000021, 035, 048, 054, 060, 083 | Unchanged: one input area below the canvas, with the radial menu, acting on the active chat. |
| US-000063, 081, 082, 094, 095 | Unchanged. |
| US-000026, 033 | The active chat must be clearly indicated (needs a new story). |

## Features with no user story

To be scoped later. In the implementation they should look as in the mockup,
even where they do not work yet.

| Feature | In the mockup |
|---|---|
| Active chat indication | Dark border, shadow, "To:" line above the prompt. No status label: the header shows only `#n title`. |
| Breadcrumbs | Scoped in [breadcrumbs/scope.md](../breadcrumbs/scope.md): `Conversation` label plus one crumb per chat, as many as fit, `<` `>` to scroll, active crumb bold. Parent chain, position and jump list are out. |
| Conversation switching | Menu on the first breadcrumb. Out of the breadcrumbs scope for now. |
| Action tab | Vertical bar outside the top right of each chat: focus, collapse, wrap-up, summarize, forget. |
| Focus | Shows one chat, collapses the others. |
| Collapse | Chat becomes a 200x200 square with number, title and message count. Click to expand. |
| Wrap-up | Dialog with title and summary; new chat opens next to the source. |
| Summarize | Replaces the chat content with a summary. |
| Memory usage bar | Thin bar on top of each chat, measuring the memory consumed by that chat. |
| Prompt actions | Send, Summarize, Summarize in a new Chat, New Chat: a button group right of the prompt box, top-aligned. Scoped in [prompt-actions/scope.md](../prompt-actions/scope.md). |
| Zoom and fit view | Controls at the bottom right of the canvas. |
| Pan | Drag the empty canvas. |
| Sticky header and action tab | Stay visible while scrolling a long chat. |

## Open points

- Breadcrumb parents need a parent on `Chat`, beyond the title (parent chain is out of the breadcrumbs scope until then).
- US-000083 says a new chat gets no memory from other chats; wrap-up passes a
  summary. Say whether that is allowed.
- `Chat` (in uzzo-llm) currently requires a first prompt, so an empty chat has
  no model object until the first prompt is sent.

## Follow latest content, per chat
- Chats take the height of their content, so the canvas (not the chat) scrolls vertically. "At the bottom" means the bottom of the chat is inside the canvas viewport.
- Each `ChatColumn` keeps its own follow state, refreshed whenever the user scrolls the canvas (and after content changes). New content of the active chat that was following scrolls the canvas to its bottom; an inactive chat never moves the canvas.
- Each chat shows a down-arrow marker, centered at the bottom of the visible part of the chat, while its bottom border is below the viewport. The marker is derived only from geometry (canvas scroll, viewport, content size, zoom), recomputed on each change: no timers, no "unseen" state.
- Clicking the marker scrolls the canvas so that the bottom of the chat is in view with a small margin.

## Marker for the oldest end
- Each chat also shows a marker for its oldest end (top for newest at bottom, bottom for newest on top) while that end is outside the viewport, with the opposite arrow and accessible text "Scroll to the oldest messages of the chat".
- Both markers can show at once (top and bottom of the visible part of the chat, centered on it).
- Clicking it scrolls that end into view with a small margin and stops automatic following for the chat. Canvas columns only.
