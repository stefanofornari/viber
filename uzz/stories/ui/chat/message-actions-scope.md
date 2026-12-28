# Project Name: Viber — Message Actions
**Version:** 0.1.0

> The Viber side of this scope now lives in the repo, in `uzz/stories/ui/chat/scope.md`. The library is now called `ste-fx-components`; this doc keeps the notes for building `ActionTitledPane` there.

## Overall Description

Each chat message pane gets action buttons in its title. The first action copies the pane's messages to the clipboard.

**Component** — `ActionTitledPane`, a reusable `TitledPane` subclass, lives in the `ste-fx-components` library (the renamed `fx-radial-menu` repository, which also keeps `RadialMenu`). It has no dependency on Viber or its chat model and ships its own stylesheet.
- `actions()` returns the `ObservableList<Node>` shown in the title. A public `getActions()` alias returns the same list, so FXML can declare `<actions>`.
- `setText()` and `getText()` behave as in `TitledPane`.
- The title takes the free space and the actions sit on the right. A long title is truncated and the actions stay visible.

**Copy action** — `MessagePane` and `ToolMessagePane` extend `ActionTitledPane`, keep the messages they show and add one Copy button.
- The clipboard receives plain text: each message's `content()`, in the order received, joined with `\n`, with no role or type headers.
- A tool pane copies the invocation JSON, then the result. Before the result arrives it copies the invocation only.
- An ask-tool response pane copies the response content, not the formatted question shown on screen.
- While a response is streaming, Copy takes what has arrived so far.
- A "Copied!" tooltip confirms the action.

## In-Scope Capabilities
* **ste-fx-components**:
  - [ ] Rename the `fx-radial-menu` artifact to `ste-fx-components`, keeping the `ste.fx.control` packages.
  - [ ] Provide `ActionTitledPane` with `actions()`.
  - [ ] Allow actions to be declared in FXML through a public `getActions()` alias.
  - [ ] Keep the actions right-aligned and visible when the pane is resized, without the pane growing on its own.
  - [ ] Clicking an action does not expand or collapse the pane.

* **Viber**:
  - [ ] Depend on `ste-fx-components` in place of `fx-radial-menu`.
  - [ ] Show a Copy button in the title of message and tool panes, expanded or collapsed.
  - [ ] Copy every message of the pane in the format above.
  - [ ] Confirm the copy with a "Copied!" tooltip.

## Out-of-Scope / Future Enhancements
* Keeping indentation and blank lines in streamed replies and thoughts: a separate story. The actor currently trims each line and drops empty ones, so copied code loses its indentation.
* Other actions, and copying a whole chat.
* HTML or rich text on the clipboard.
* Copy on the questions panel.
* Moving `UserStoryEditor` headers to `ActionTitledPane`: a follow-up.

## Technical Context & Infrastructure
* **Development Toolchain**: Java, JavaFX, AtlantaFX, Ikonli (Feather), Maven, JUnit 5, TestFX, AssertJ, TDD workflow.
* **Target Systems/Platforms**: ViberFX standalone application and hosts embedding the chat renderer.
* **Project Reference Docs**:
  - Coding Standard: `project/coding_standard.md`
  - Development Framework: `project/development_framework.md`

### Keywords
message pane, copy, clipboard, TitledPane, ActionTitledPane, ste-fx-components, scope