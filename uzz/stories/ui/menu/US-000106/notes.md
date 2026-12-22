# Notes for US-000106

- Scanning lives in `storyeditor.StoryCatalog` / `StoryEntry` (reusable by US-000110 for the next ID); the dialog is `cli.StorySearchDialog` (FXML + `Dialog<StoryEntry>`).
- A story is any `<domain>/US-*/US-*.md`; `scope.md`, `notes.md` and files directly in the root are ignored. The title is taken from the first `## ` heading after ` — `.
- The dialog is shown non-modally (`show()`); its result will be used by US-000108 to open the editor.
- `New User Story` is present but disabled until US-000110.
- `MainAppController.storiesRoot` (package-private) overrides the default `<user.dir>/uzz/stories`, for tests.
