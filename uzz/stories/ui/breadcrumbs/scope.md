# Project Name: Viber - Chat canvas breadcrumbs
**Version:** 0.1.0

## Overall Description

The thin bar above the chat canvas of the standalone ViberFX main window shows breadcrumbs: a first `Conversation` crumb followed by one crumb per chat, in canvas order, each labelled `#n title`. The breadcrumbs are the navigation of the canvas: they show where the active chat is among the chats and let the user jump to any chat.

**Layout** — the crumbs are laid out in a single row and the row shows as many whole crumbs as fit the width available to it; a crumb is never shown partly. There is no drop-down or overflow menu. When not all the crumbs fit, two small buttons, `<` and `>`, scroll the row one crumb at a time towards the start or the end; they are shown only while some crumbs are hidden, and each is disabled when there is nothing more to scroll on its side. The row is recomputed when the bar is resized, and when chats are added, removed or renamed. A long title is truncated with an ellipsis and shown in full in a tooltip. The `<` button sits just before the first visible crumb and the `>` button just after the last one, not at the edge of the bar. The zoom controls keep their place at the right of the bar.

**Active chat** — the crumb of the active chat is shown in bold and is not clickable. All the other chat crumbs are clickable. The `Conversation` crumb is a plain label: it is not clickable and has no menu.

**Navigation** — clicking the crumb of a chat makes it the active chat and scrolls the canvas so that the chat is visible. If the chat is collapsed, it is expanded; if the canvas is in focus mode, focus mode ends. When the active chat changes by other means (click on a column, New Chat, forget, collapse of the active chat), the row scrolls just enough to keep the active crumb visible.

## In-Scope Capabilities

* **Crumb list**:
  - [ ] Show a first `Conversation` crumb followed by one crumb per chat, in canvas order, each labelled `#n title`.
  - [ ] Keep the crumbs in sync when chats are added, removed, renamed, or when numbering changes.
  - [ ] Truncate a long title with an ellipsis and show the full `#n title` in a tooltip.
  - [ ] The `Conversation` crumb is a plain label: not clickable, no menu.

* **Fit and scroll**:
  - [ ] Show as many whole crumbs as fit the width available to the row, never a partly visible one.
  - [ ] Recompute the visible crumbs when the bar is resized.
  - [ ] Show `<` and `>` buttons only while some crumbs are hidden: `<` just before the first visible crumb, `>` just after the last visible one (not right-aligned).
  - [ ] Each button scrolls the row by one crumb and is disabled at the corresponding end of the row.
  - [ ] No drop-down, overflow menu or wrapping onto a second line.
  - [ ] Keep the zoom controls at the right of the bar, unaffected by the crumbs.

* **Active chat**:
  - [ ] The crumb of the active chat is bold and not clickable.
  - [ ] The other chat crumbs are clickable.
  - [ ] When the active chat changes, the bold crumb moves accordingly.
  - [ ] When the active chat changes by other means than a crumb, scroll the row just enough to show its crumb.

* **Navigation**:
  - [ ] Clicking a chat crumb makes that chat the active chat.
  - [ ] Clicking a chat crumb scrolls the canvas horizontally so that the chat is visible.
  - [ ] Clicking the crumb of a collapsed chat expands it.
  - [ ] Clicking a chat crumb while the canvas is in focus mode ends focus mode.

## Out-of-Scope / Future Enhancements

* Parent chain of the active chat (needs a parent on `Chat`, a model change in uzzo-llm).
* Conversation switching, or a menu on the `Conversation` crumb.
* Position `n/total` and a jump list.
* Drop-down or overflow menu for the hidden crumbs.
* Keyboard navigation of the crumbs, and keyboard shortcuts to move between chats.
* Scrolling the row with the mouse wheel or by dragging.
* Reordering chats by dragging crumbs.
* Busy indicator, memory usage or any other status on a crumb.
* Breadcrumbs in the embeddable component, the Dev Mode window, `ViberNB` or `ViberCLI`.
* Persisting the scroll position of the row.

## Technical Context & Infrastructure

* **Development Toolchain**: Java 21+, JavaFX, AtlantaFX, Maven, JUnit 5, TestFX, AssertJ, TDD-oriented workflow
* **Target Systems/Platforms**: Standalone ViberFX main window (`CanvasBar` above the `ChatCanvas`)
* **Project Reference Docs**:
  - Coding Standard: `uzz/project/coding_standard.md`
  - Development Framework: `uzz/project/development_framework.md`
  - Chat canvas notes: `uzz/stories/ui/chat-canvas/notes.md`
  - Mockup: `uzz/project/mockups/Viber.dc.html`

### Keywords
* breadcrumbs
* navigation
* chat canvas
* active chat
* overflow
* scroll buttons
* viberfx
