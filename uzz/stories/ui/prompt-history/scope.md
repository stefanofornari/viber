# Feature: ViberFX Prompt History

## Overall Description

Add a global prompt history to the ViberFX standalone desktop application. Users can recall previous prompts using **Ctrl+ArrowUp** (older) and **Ctrl+ArrowDown** (newer) while the prompt input area is focused. History persists to disk across application restarts and holds up to 200 entries; when the limit is reached the oldest entries are dropped (FIFO). Multi-line prompts are stored as a single entry. Recalling a history entry replaces the current input content. The history file is stored in the platform-appropriate user data directory using the `dev.dirs.directories.ProjectDirectories` library (same location as application logs).

## In-Scope Capabilities

* **Prompt History Storage**:
  - [ ] Maintain an in-memory list of up to 200 prompt strings
  - [ ] Persist history to a file on disk using the platform-appropriate user data directory (via `dev.dirs.directories.ProjectDirectories`, same as application logs)
  - [ ] Load history from disk at application startup
  - [ ] Save history to disk when a new prompt is added or on clean shutdown
  - [ ] When adding a new prompt and the limit is reached, remove the oldest entry (FIFO)
  - [ ] Store multi-line prompts as a single history entry

* **Keyboard Navigation**:
  - [ ] Bind **Ctrl+ArrowUp** to recall the previous (older) prompt in history
  - [ ] Bind **Ctrl+ArrowDown** to recall the next (newer) prompt in history
  - [ ] When at the oldest entry, further Ctrl+ArrowUp has no effect
  - [ ] When at the newest entry (or beyond), further Ctrl+ArrowDown has no effect
  - [ ] Recall replaces the current prompt input content entirely
  - [ ] Navigation only active when the prompt `TextArea` has focus

* **Integration**:
  - [ ] Apply to the standalone ViberFX main window prompt input area
  - [ ] History is global (shared across all chat tabs)
  - [ ] Do not add history to the embeddable JavaFX component, `ViberCLI`, `ViberNB`, or Dev Mode

## Out-of-Scope / Future Enhancements

* Search/filter history by text
* Timestamps or metadata on history entries
* Per-chat history isolation
* History synchronization across multiple running instances
* Keyboard shortcut customization
* Visual history picker / dropdown UI
* History export/import
* History size configuration (hardcoded to 200)

## Technical Context & Infrastructure

* **Development Toolchain**: Java 21, JavaFX 23.0.2, CommonsFX, AtlantaFX, Maven, JUnit 5, TestFX, AssertJ, TDD-oriented workflow
* **Target Systems/Platforms**: Standalone ViberFX desktop application only
* **Project Reference Docs**:
  - Coding Standard: `uzz/project/coding_standard.md`
  - Development Framework: `uzz/project/development_framework.md`

### Keywords

- javafx
- gui
- prompt-history
- keyboard-shortcut
- ctrl-arrow
- persistence
- viberfx
