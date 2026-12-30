# Project Name: Viber — Main menu (domain: ui/menu)
**Version:** 0.1.0

## Overall Description
The menu bar of the standalone ViberFX main window (`MainAppWindow.fxml`, `MainAppController`) and everything its items trigger. It has four menus: **File**, **Actor**, **Uzzo**, **Help**.

**File** — **Settings** opens the Settings panel (sound notification, see [ui scope](../scope.md)); **Quit** (Shortcut+Q) exits the application. Both exist already.

**Actor** — check items **Manual**, **LLM**, **Scope**, **Story**, **Coding**, one active at a time; selecting one switches the actor of the current chat tab (the radial phase selector has parity with it, see [ui scope](../scope.md)). Existing, unchanged by this scope: Explore is not added to this menu.

**Help** — **About Viber** opens the About dialog. Existing.

**Uzzo** — a new top-level menu, placed between Actor and Help, that lets the **User** find, edit and create user stories of the knowledge base without leaving Viber. It holds two items: **Edit User Story…** and **New User Story**. It wires the existing `UserStoryEditor` control (see [storyeditor scope](../../storyeditor/scope.md)) into the main application. The rest of this document describes the Uzzo menu behaviour.

**Knowledge base location** — stories are read from and saved to `uzz/stories` under the project base directory ([Projects scope](../../project/scope.md)). If that folder does not exist, the user is told so and no dialog is opened.

**Search form (Edit User Story…)** — opens a form defined in FXML with a controller, styled with AtlantaFX. The user types some text; the form lists every story whose `<code> - <title>` contains the text (case-insensitive substring; code = story ID such as `US-000064`, title = the heading title). The search runs as the user types, and an empty text lists all stories. Each result is shown as `<domain>/<subdomain>/.../<US-ID> - <title>` (e.g. `storyeditor/US-000064 - UserStory model`), sorted by path. Only the code and the title are searched, not the story body. Picking a result (double-click or Enter, or an Open button) closes the form and opens the story in the editor. If nothing matches, the form shows an empty list with a "no stories found" hint.

**Editing** — the story opens in a window hosting `UserStoryEditor`, loaded from `uzz/stories/<domain>/<US-ID>/<US-ID>.md`. Saving writes back to the same file. The editor warns about unsaved changes on close.

**Domain in the editor** — `UserStoryEditor` is extended with a **domain** field (e.g. `storyeditor` or `ui/chat-canvas`), shown with the ID and title. The domain is part of the story identity (`<domain>/<US-ID>`), is derived from the folder path when a story is loaded, and is required to save. For an existing story the domain is read-only: moving a story between domains is out of scope.

**New User Story** — opens the editor with an empty story, with the next ID pre-assigned (highest `US-NUMBER` found under `uzz/stories` + 1, zero-padded to 6 digits, per the User Story Standard), status `TODO`, and an editable domain field (existing domain suggested, new domain allowed). Nothing is written to disk until the user saves; on save the file is created at `uzz/stories/<domain>/<US-ID>/<US-ID>.md`, creating folders as needed. Saving is refused with a message if the domain is empty or invalid (must be a relative path of folder names, no `..`). If the ID has been taken in the meantime, the save is refused with a message.

**Decisions taken** — new top-level Uzzo menu; KB root is `uzz/stories` in the project base directory; search covers code and title only; domain added to the editor rather than asked in a separate dialog; domain read-only for existing stories; IDs assigned at the opening of the new-story editor, file created on first save.

**Assumptions** (to confirm) — substring, case-insensitive matching; editor opens in a separate window (not a chat tab); search runs live as the user types.

## In-Scope Capabilities
* **Existing menus (documented, unchanged)**:
  - [ ] File: Settings, Quit; Actor: Manual, LLM, Scope, Story, Coding; Help: About Viber
* **Uzzo menu**:
  - [ ] Top-level **Uzzo** menu, between Actor and Help, in the main window with **Edit User Story…** and **New User Story** items
* **Search (FXML)**:
  - [ ] Search form with text field and result list, defined in FXML + controller, AtlantaFX styled
  - [ ] Scan `uzz/stories` for stories and match the text against `<US-ID> - <title>` (case-insensitive, live)
  - [ ] List results as `<domain>/<subdomain>/.../<US-ID> - <title>`, sorted by path; empty-result hint
  - [ ] Pick a result (double-click / Enter / Open button) to open it in the editor
  - [ ] Message when `uzz/stories` is missing
* **Editor integration**:
  - [ ] Window hosting `UserStoryEditor` to open an existing story and save it back to its file
  - [ ] Unsaved-changes warning on close
  - [ ] `domain` property and field in `UserStory` / `UserStoryEditor` (derived from path on load, read-only for existing stories, required on save)
  - [ ] Include the domain in the story identity shown by the editor
* **New story**:
  - [ ] Next-ID computation from the folders under `uzz/stories`
  - [ ] Empty story with pre-assigned ID, status `TODO` and editable domain
  - [ ] Create `uzz/stories/<domain>/<US-ID>/<US-ID>.md` on first save, with folders as needed
  - [ ] Validation of domain and ID collision on save, reported to the user
* **Testing**:
  - [ ] TestFX headless tests for menu, search, selection and new-story flows; unit tests for search/matching and next-ID

## Out-of-Scope / Future Enhancements
* Adding, removing or renaming File, Actor or Help items (including adding Explore to the Actor menu)
* Behaviour of the Settings panel, About dialog and actor switching themselves (see [ui scope](../scope.md))
* Searching the story body, status, role or other fields; regex or fuzzy search
* Moving a story to another domain, renaming or deleting stories
* Updating `index.md`, domain `scope.md` files or `notes.md` when a story is created or edited
* Configurable KB root, picking a folder at runtime, multiple KB roots
* Editing several stories at once, tabs for editors
* Wiring into the Viber chat flow, actors or the Story phase
* Validation against INVEST or Gherkin semantics (see storyeditor scope)
* Creating or choosing domains with a tree browser (domain is typed as text)
* NetBeans (`ViberNB`) and CLI integration

## Technical Context & Infrastructure
* **Development Toolchain**: Java, JavaFX (FXML), AtlantaFX, Maven, JUnit 5, TestFX, AssertJ (BDD `then()`), headless tests, TDD
* **Target Systems/Platforms**: ViberFX standalone desktop application (`MainAppWindow.fxml`, `MainAppController`)
* **Project Reference Docs**:
  - Coding Standard: `uzz/project/coding_standard.md`
  - Development Framework: `uzz/project/development_framework.md`
  - User Story Standard: `uzz/skills/kb/references/user_story.md`
  - Related scope: `uzz/stories/storyeditor/scope.md`

### Keywords
* main-menu
* menu-bar
* uzzo-menu
* user-story-search
* user-story-editor
* new-user-story
* domain
* fxml
* atlantafx
* testfx
