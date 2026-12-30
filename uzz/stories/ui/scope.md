# Feature: Viber UI — Radial Phase Selector, Status Line, Prompt History, and Sound Notification

## Overall Description

Improvements to Viber's JavaFX chat interface.

**Chat** — scrolling, chat tab lifecycle, conversation interruption and message actions. See [chat/scope.md](chat/scope.md).

**Radial phase selector** — the standalone ViberFX main window has a permanently visible radial control immediately to the left of the prompt input. The control exposes the workflow modes Scope, Story, Code, and Explore as radial wedges around a central hub, providing a direct alternative to selecting actors from the Actor menu. The radial is inline with the prompt `TextArea`, its overall diameter matches the input area height, and it occupies a fixed circular slot that never widens the input area. The central hub shows the active mode and a neutral indicator when a non-radial actor (Manual or LLM) is active. Selecting a wedge has exact behavioral parity with the corresponding menu action.

**Status line** — the standalone ViberFX main window has a read-only status line at the bottom, below the conversation and prompt area, showing the project name and the project base directory. The project name is the first level-1 heading of `uzz/project/overview.md` (resolved against the base directory); when the file is missing, unreadable or has no such heading, the name of the base directory's folder is shown instead. The base directory is defined in the [Projects scope](../project/scope.md): the `--project <dir>` value, or `user.dir` by default, the same directory the actors' file tools are rooted at. The full absolute path is shown, truncated in the middle when it does not fit, with the full path in a tooltip. Both values are read once at startup.

**Prompt history** — the standalone ViberFX main window keeps a global history of up to 200 prompts, persisted to disk across restarts. While the prompt input area is focused, Ctrl+ArrowUp and Ctrl+ArrowDown navigate the history; recalling an entry replaces the current input. Multi-line prompts are stored as a single entry. See [prompt-history/scope.md](prompt-history/scope.md).

**Breadcrumb navigation** — the bar above the chat canvas shows a `Conversation` crumb and one crumb per chat, as many as fit, with `<` `>` buttons to scroll the rest; clicking a crumb shows and selects that chat, whose crumb is bold and no longer clickable. See [breadcrumbs/scope.md](breadcrumbs/scope.md).

**Prompt actions** — the prompt area shows, to the right of the prompt text area and top-aligned with it, four buttons: Send, Summarize, Summarize in a new Chat and New Chat. They act on the active chat (New Chat adds an empty one) and duplicate the Wrap-up and Summarize buttons of the chat action tab and the `New Chat` tile. See [prompt-actions/scope.md](prompt-actions/scope.md).

**Canvas background** — the chat canvas shows a subtle, user-selectable background pattern (default Viber logo). See [chat-canvas/scope.md](chat-canvas/scope.md).

**Main menu** — the menu bar of the standalone ViberFX main window (File, Actor, Uzzo, Help), with all its items and the dialogs they open, is scoped in [Menu scope](menu/scope.md).

**Sound notification** — Viber plays a configurable sound when a chat round-trip with the LLM completes and the chat becomes ready for input again. The user can select a WAV file or mute the sound via a Settings panel (opened from the File menu, see [Menu scope](menu/scope.md)). The sound plays only when the Viber window is not in the foreground. The sound player is available as a shared service so other components (e.g., AskTools while waiting for an answer) can also play it.

## In-Scope Capabilities

* **Chat**:
  - [ ] [Chat feature scope](chat/scope.md): scrolling, tab lifecycle, conversation interruption and message actions

* **Canvas Background**:
  - [ ] [Canvas background pattern scope](chat-canvas/scope.md)

* **Radial Phase Selector**:
  - [ ] Render a permanently visible radial control immediately left of the prompt `TextArea` in the standalone ViberFX main window.
  - [ ] Constrain the whole radial control (diameter) to the current height of the input area.
  - [ ] Expose exactly four wedges: Scope, Story, Code, and Explore.
  - [ ] Map Scope to the existing `switchToScopeActor()` behavior, Story to `switchToStoryActor()`, Code to `switchToCodingActor()`, and Explore to the same behavior as the Actor menu's LLM option (`switchToLangChain4jActor()`).
  - [ ] Treat Explore as a label/alias for the existing LLM actor; do not introduce a separate ExploreActor implementation.
  - [ ] Keep all wedges visible at all times; there is no collapse/expand trigger.
  - [ ] Implement the control with `fx-radial-menu` (`RadialMenu`, `MenuItem`, selection callback) per `uzz/library/ste-fx-controls/README.md`.
  - [ ] Show the active mode in the central hub: Scope, Story, Code, or Explore; show a neutral indicator when the active actor was selected from the Actor menu as Manual or LLM.
  - [ ] Highlight the active wedge when Scope, Story, Code, or Explore was selected from the radial; clear the radial highlight when the actor is switched from the Actor menu.
  - [ ] Keep radial state synchronized when the actor is switched through the existing Actor menu.
  - [ ] Do not show a Scope/Story/Code phase indicator when Explore is active.

* **Inline Layout**:
  - [ ] Place the radial control in the same horizontal row as the prompt `TextArea`, with the radial on the left.
  - [ ] Give the radial a fixed circular footprint; hovering or selecting wedges must not change its width or the row layout.
  - [ ] Let the prompt `TextArea` keep all remaining horizontal space; the radial must not expand the input area width.
  - [ ] Track input area height changes, including when the prompt grows and when a `QuestionsPane` is inserted and the prompt is constrained to `ASK_TOOL_PROMPT_HEIGHT`.
  - [ ] Remain circular and square as its height tracks the input area.
  - [ ] Avoid overlapping the `scopePhaseIndicator` label below the prompt.

* **Selection and State Parity**:
  - [ ] Selecting a radial wedge performs the same immediate actor switch as the corresponding Actor menu action.
  - [ ] Switching between Scope, Story, and Code from either the radial selector or Actor menu changes the actor for the current chat tab without creating another chat or tab.
  - [ ] The selected actor receives the current chat's existing conversation history as context for subsequent prompts; the conversation remains in the same tab.
  - [ ] A newly created chat starts with fresh actor memory and does not inherit memory from a different chat.
  - [ ] Preserve existing API-key validation, failure handling, and error messages for LLM, Explore, and phase initialization.
  - [ ] Preserve existing `scopePhaseIndicator` text and styling behavior after a radial selection.
  - [ ] Leave the existing Actor menu unchanged (see [Menu scope](menu/scope.md)).

* **Status Line**:
  - [ ] Render a read-only status line at the bottom of the standalone ViberFX main window (`MainAppWindow`), below the conversation/input `SplitPane`, spanning the window width.
  - [ ] Show the project name and the base directory in the status line.
  - [ ] Take the project name from the first level-1 heading (`# `) of `uzz/project/overview.md`, resolved against the base directory.
  - [ ] Fall back to the name of the base directory's folder when `uzz/project/overview.md` is missing, unreadable, or has no non-blank level-1 heading.
  - [ ] Use the project base directory ([Projects scope](../project/scope.md)), consistent with the directory used by the actors' file tools.
  - [ ] Show the full absolute path of the base directory, truncated in the middle when it does not fit the available width, with the full path in a tooltip.
  - [ ] Read both values once at startup; the status line does not refresh while the application is running.
  - [ ] A missing or unreadable `overview.md` is not an error: no dialog, no exception, and the main window still opens.
  - [ ] Leave the layout of the `SplitPane`, prompt row, radial slot and `scopePhaseIndicator` unchanged.

* **Prompt History**:
  - [ ] [Prompt history feature scope](prompt-history/scope.md)

* **Sound Notification**:
  - [ ] Play a configurable WAV sound via `javax.sound.sampled.Clip` when an LLM round-trip completes and the chat becomes ready for input
  - [ ] Play the sound only when the Viber main window is not in the foreground (not focused)
  - [ ] Respect the mute setting — no sound when muted
  - [ ] Volume control: adjustable volume level (0–100%) in addition to mute
  - [ ] Settings panel to select a WAV file, set volume, or mute (opened from File > Settings, see [Menu scope](menu/scope.md))
  - [ ] Persist the WAV file path, volume level, and mute state across restarts (Java Preferences API)
  - [ ] Expose a shared `SoundPlayer` service available to other classes (e.g., AskTools while waiting for an answer)
  - [ ] Default state: muted, no WAV file configured

* **Breadcrumb Navigation**:
  - [ ] [Breadcrumb navigation feature scope](breadcrumbs/scope.md)

* **Prompt Actions**:
  - [ ] [Prompt actions feature scope](prompt-actions/scope.md)

* **Main Menu**:
  - [ ] [Menu feature scope](menu/scope.md): File, Actor, Uzzo and Help menus

* **Integration**:
  - [ ] Add the `com.github.stefanofornari:fx-radial-menu:1.0-SNAPSHOT` Maven dependency.
  - [ ] Apply the radial menu AtlantaFX integration stylesheet as documented, after the application theme, if required for visual consistency.
  - [ ] Keep UI construction separate from business logic according to `uzz/project/coding_standard.md`.

## Out-of-Scope / Future Enhancements

* Adding the radial phase selector to the embeddable JavaFX component, the Dev Mode conversation editor, `ViberNB`, or `ViberCLI`.
* Exposing Manual as a radial wedge, or exposing LLM and Explore as separate wedges.
* Implementing an independent `ExploreActor` or changing LLM actor behavior.
* Changes to conversation-history storage, chat persistence, archive/forget behavior, or phase completion detection beyond providing the current chat's history to the selected actor.
* Creating a separate chat or tab when switching activities, or reopening an archived chat as part of activity switching.
* Automatic activity selection, workflow orchestration, or automatic phase transitions.
* Custom animations, tooltips, keyboard accelerators, or accessibility enhancements beyond `fx-radial-menu` defaults.
* User-resizable radial size beyond tracking the input area height.
* Persisting the active mode across application restarts.
* Adding the status line to the embeddable JavaFX component, the Dev Mode window, `ViberNB`, or `ViberCLI`.
* Creating, seeding or editing `uzz/project/overview.md` (neither by the application nor from the status line).
* Refreshing or watching the status line while the application is running (project or file changes, changing directory).
* Making the project name or working directory selectable, clickable or editable (copy path, open folder, switch project).
* Showing further information in the status line (version, Git branch, active actor or model, connection state).
* Reading any other `overview.md` field (version, group/artifact ID) or other formats (front matter, non-`#` first lines).
* Choosing or changing the base directory: owned by the [Projects scope](../project/scope.md).
* Playing sound when the Viber window is in the foreground.
* Network or URL-based sound sources.
* Multiple distinct sounds for different events (e.g., error, success).
* Testing sound playback in headless CI environments.

## Technical Context & Infrastructure

* **Development Toolchain**: Java 21, JavaFX 23.0.2, CommonsFX, AtlantaFX, Maven, JUnit 5, TestFX, AssertJ, TDD-oriented workflow
* **Target Systems/Platforms**: Standalone ViberFX desktop UI (radial phase selector, status line, sound notification)
* **Audio API**: `javax.sound.sampled.Clip` (JDK built-in, no extra dependency)
* **Persistence**: Java Preferences API (`java.util.prefs.Preferences`) for WAV path, volume, and mute state
* **Project Reference Docs**:
  - Coding Standard: `uzz/project/coding_standard.md`
  - Development Framework: `uzz/project/development_framework.md`
  - Radial Menu Component: `uzz/library/ste-fx-controls/README.md`

### Keywords
- javafx
- gui
- radial-menu
- phase-selector
- scope-story-code
- explore
- actor-selection
- viberfx
- status-line
- project-name
- working-directory
- overview
- escape-key
- langchain4j
- streaming
- threading
- asktools
- sound
- notification
- wav
- settings
- preferences
