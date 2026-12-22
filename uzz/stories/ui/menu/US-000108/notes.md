# Notes for US-000108

- `cli.StoryEditorWindow` (FXML + `UserStoryEditor`) is a non-modal `Stage` with a Save button; it is created by `MainAppController.openStory` when the search dialog produces a result (Open button, double-click or Enter).
- Unsaved changes are detected in the window by comparing the editor markdown with the one at load/last save, since the editor control has no dirty flag yet (US-000072). Switch to that property when it exists.
- Close with changes asks Save / Discard / Cancel; a failed save keeps the window open.
- Saving rewrites the file from the model, so formatting not preserved by the markdown round-trip is normalised.
- Load and parse errors are reported in an error alert and no window is shown.
