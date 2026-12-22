# Project Name: Viber - Prompt actions
**Version:** 0.1.0

## Overall Description

The prompt area of the standalone ViberFX main window, below the chat canvas, shows a group of four buttons to the right of the prompt text area. The group is top-aligned with the text area, has a fixed width, and the text area takes the remaining width and the height of the group. The radial menu on the left and the `To:` line above the text area do not change. From top to bottom the buttons are:

1. **Send**: sends the prompt to the active chat, exactly as Ctrl+Enter does (Ctrl+Enter keeps working, Enter still inserts a new line). It is the primary button, in the dark style of the mockup. It is disabled while the prompt is blank.
2. **Summarize**: replaces the content of the active chat with a summary, as the Summarize button of the chat action tab does. It is disabled when the active chat has no messages.
3. **Summarize in a new Chat**: opens the Wrap-up dialog for the active chat, as the Wrap-up button of the chat action tab does: the user edits the title and the summary, and on confirmation a new chat is created next to the active one. It is disabled when there is no active chat.
4. **New Chat**: adds an empty chat at the end of the canvas and makes it the active chat, as the `New Chat` tile of the canvas does. It is always enabled.

Send, Summarize and Summarize in a new Chat act on the active chat, the one named on the `To:` line. Each button shows a small icon and its label; the icons of Summarize and Summarize in a new Chat are those of the action tab, and the tooltip explains the action.

The same actions stay available in the action tab of each chat (Wrap-up, Summarize) and in the `New Chat` tile: the buttons are a second way to reach them, and both ways run the same behaviour. What Summarize and Wrap-up do is defined in `uzz/stories/ui/chat-canvas/notes.md`.

Not implemented yet in the application: Summarize and the Wrap-up dialog. Until their stories are done their buttons appear as in the mockup and behave as the action tab buttons do today (tooltip "(TODO)", no effect); their disabled rules above apply once they are implemented. Send and New Chat work from the start ([US-000104](US-000104/US-000104.md)).

## In-Scope Capabilities

* **Layout**:
  - [ ] A group of four buttons to the right of the prompt text area, top-aligned with it, in the order Send, Summarize, Summarize in a new Chat, New Chat.
  - [ ] The group has a fixed width; the text area takes the remaining width and the height of the group.
  - [ ] Each button has an icon, a label and a tooltip; Send is the primary button.

* **Send**:
  - [ ] Sends the prompt text to the active chat, like Ctrl+Enter.
  - [ ] Disabled while the prompt is blank.

* **Summarize**:
  - [ ] Replaces the content of the active chat with a summary, like the action tab button.
  - [ ] Disabled when the active chat has no messages.

* **Summarize in a new Chat**:
  - [ ] Opens the Wrap-up dialog for the active chat, like the action tab button.
  - [ ] Disabled when there is no active chat.

* **New Chat**:
  - [ ] Adds an empty chat at the end of the canvas and makes it active, like the `New Chat` tile.

* **Mockup**:
  - [ ] `uzz/project/mockups/Viber.dc.html` shows the group and the behaviour above.

## Out-of-Scope / Future Enhancements

* Removing the Wrap-up and Summarize buttons from the action tab, or the `New Chat` tile.
* Renaming Wrap-up in the action tab and in the dialog (the button is called Summarize in a new Chat).
* Putting the buttons in the bar above the canvas.
* Keyboard shortcuts for Summarize, Summarize in a new Chat and New Chat.
* A Stop or Cancel button while a chat is waiting for an answer.
* Icon-only buttons or a different layout when the window is narrow: the group keeps its width and the text area shrinks.
* Choosing where the new chat is placed, or its title, other than in the Wrap-up dialog.
* The Summarize and Wrap-up logic, the summary content and the Send behaviour itself (separate stories).
* Changes to the radial menu, the `To:` line, prompt history and the status line.

## Technical Context & Infrastructure

* **Development Toolchain**: Java 21+, JavaFX, AtlantaFX, Maven, JUnit 5, TestFX, AssertJ, TDD-oriented workflow
* **Target Systems/Platforms**: Standalone ViberFX main window (`promptRow` of `MainAppWindow.fxml`)
* **Project Reference Docs**:
  - Coding Standard: `uzz/project/coding_standard.md`
  - Development Framework: `uzz/project/development_framework.md`
  - Chat canvas notes: `uzz/stories/ui/chat-canvas/notes.md`
  - Mockup: `uzz/project/mockups/Viber.dc.html`

### Keywords
* prompt-area
* send
* summarize
* wrap-up
* new-chat
* chat-canvas
* mockup
