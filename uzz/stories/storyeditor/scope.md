# Domain Name: Viber — User Story Editing
**Version:** 0.2.0

## Overall Description
Viber edits user stories with the `UserStoryEditor` control of `ste-fx-controls` (see `uzz/library/ste-fx-controls/README.md`). The control and its model work on a story in memory; Viber is the application that reads and writes the story files and tells the user when that fails.

**Story files** — a story is read from and written to a UTF-8 markdown file. The domain of a story is the folder path between `uzz/stories` and the story folder. A file that cannot be read or is not a story is reported and does not replace the story shown.

**Dev mode window** — the Manual Actor (`FXActor`, `DevModeWindow`) shows the editor to open, edit and save a story file, and to load a sample "LLM-proposed" story.

**Story editor window** — opened from the Uzzo menu (see the `ui/menu` stories).

## In-Scope Capabilities
* **Story files**:
  - [x] Read and write story files, with errors reported to the user
* **Integration**:
  - [x] Editor in the Manual Actor dev mode window

## Out-of-Scope / Future Enhancements
* Changes to the editor itself: they belong to `ste-fx-controls`
* Wiring into the Viber chat flow, actors or the Story phase
* `index.md` maintenance

## Technical Context & Infrastructure
* **Development Toolchain**: Java, JavaFX, `ste-fx-controls`, Maven, JUnit 5, TestFX, AssertJ (BDD `then()`), headless tests, TDD
* **Project Reference Docs**:
  - Coding Standard: `uzz/project/coding_standard.md`
  - Development Framework: `uzz/project/development_framework.md`

### Keywords
* user-story-editor
* story-files
* persistence
