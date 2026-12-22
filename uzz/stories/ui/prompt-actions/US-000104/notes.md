# Implementation Notes

- The group is a `VBox` (`promptActions`, fixed width 200) added as third child of `promptRow` in `MainAppWindow.fxml`, so the existing child indexes of the prompt row (radial slot 0, prompt 1) are unchanged. The prompt text area keeps filling the row height; the group is top-aligned.
- Send is bound to the prompt: disabled while the text is blank. It calls `handleSend()`, the same method Ctrl+Enter calls.
- New Chat calls `startNewChat()`, the handler of the canvas `New Chat` square.
- Summarize and Summarize in a new Chat have empty handlers and a "(TODO)" tooltip, like the buttons of the chat action tab. Their disabled rules from the scope are left to the stories that implement them.
- The send shortcut in the app is Ctrl+Enter (Enter inserts a new line); the scope and the mockup were corrected from "Enter" to "Ctrl+Enter".
- Written without being able to build or run the tests in the authoring environment (SNAPSHOT dependencies and Maven Central are not reachable there): the tests in `MainAppControllerTest` have not been run.

### Keywords
- prompt-area
- implementation-notes
