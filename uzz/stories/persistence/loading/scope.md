# Project Name: Viber — Responsive Loading of Saved Chats (domain: persistence/loading)
**Version:** 0.1.0

## Overall Description

With a big saved chat, Viber shows a black window, then a chat with no content that does not react, and only at the end the whole content. Saved chats shall instead be loaded without blocking the UI. This refines "What happens at startup" in the [persistence scope](../scope.md).

**Window first** — the window is shown and reacts before any saved chat is loaded. Saved chats are read and parsed away from the UI thread.

**Gradual loading** — the panes of a chat are added in small batches, in conversation order, so that the UI can paint and respond in between. Batches are bounded by time, not by number of panes. A spinner shows in the chat until all its panes are there. Several chats load one after another.

**Collapsed chats** — a chat restored collapsed does not build its panes at startup. They are loaded when the chat is expanded, with the same spinner and gradual loading. Its title and token usage show as today.

**While a chat loads** — the panes already shown can be scrolled, expanded and copied, and a prompt can be typed. Send is enabled for that chat only when it is loaded. Panes arrive already collapsed or expanded as they should end up (only the first prompt expanded). The view follows the newest pane, unless the user scrolls away.

The same loading applies to every way of loading a saved chat, not only startup.

## In-Scope Capabilities
* **Window**:
  - [ ] Show a painted, responsive window before any saved chat is loaded
  - [ ] Read and parse the saved chats off the UI thread
* **Gradual loading**:
  - [ ] Add the panes of a chat in time-bounded batches, in conversation order
  - [ ] Show a spinner in the chat until it is loaded
  - [ ] Add each pane in its final collapsed or expanded state
  - [ ] Load several chats one after another
  - [ ] Use this loading wherever a saved chat is loaded
* **Collapsed chats**:
  - [ ] Do not build the panes of a collapsed chat until it is expanded
  - [ ] Load it on first expansion, with spinner and gradual loading
* **While loading**:
  - [ ] Allow scrolling, expanding and copying the panes already shown, and typing a prompt
  - [ ] Enable Send for the chat only once it is loaded
  - [ ] Stop loading cleanly if the chat is collapsed, closed or forgotten meanwhile
  - [ ] Never save a partially loaded chat over the saved one

## Out-of-Scope / Future Enhancements
* Loading only the latest messages and fetching older ones on scroll
* Reducing the total loading time
* Unloading the panes of a chat that is collapsed again
* Changing the saved chat format
* The blank top of a long chat (rendering bug)

## Technical Context & Infrastructure
* **Development Toolchain**: Java, JavaFX, Maven, JUnit 5, TestFX, AssertJ; TDD with headless tests
* **Target Systems/Platforms**: Standalone ViberFX desktop application
* **Project Reference Docs**:
  - Coding Standard: `uzz/project/coding_standard.md`
  - Development Framework: `uzz/project/development_framework.md`

### Keywords
* persistence
* restore
* startup
* lazy-loading
* spinner
* responsiveness
