# Project Name: Viber — Canvas Background Pattern
**Version:** 0.0-SNAPSHOT

## Overall Description

The chat canvas of the standalone ViberFX main window gets a subtle decorative background pattern. The pattern is drawn on the canvas background only, behind the chat panes: message panes stay opaque, so the pattern shows only in gaps and margins and never affects message readability.

Decisions:
- **Patterns**: five patterns are provided — Dots (sparse), Dense dots, Grid, Diagonal lines, and Viber logo (the Viber logo, slightly rotated, tiled). A sixth option, None, shows the plain background as today.
- **Subtlety**: every pattern uses low contrast against the canvas background (light, low-opacity strokes/marks) so it is not intrusive for the eyes nor for the foreground content.
- **Default**: Viber logo.
- **Selection**: the user picks the pattern in the existing Settings dialog (File > Settings); the selection is previewed on the canvas immediately, persisted when the dialog is confirmed, and reverted when it is not and is persisted across restarts with the Java Preferences API, alongside the existing chat settings.
- **Embedding**: like the message order setting (US-000116), the pattern is exposed on the canvas with None as its default, so embedded hosts keep today's look; only the standalone application sets it from Settings (defaulting to Viber logo).

## In-Scope Capabilities
* **Canvas Background**:
  - [ ] Draw the selected pattern on the chat canvas background, behind the chat panes, tiling to fill the visible area as the window resizes.
  - [ ] Keep message panes opaque; the pattern never appears behind message text.
  - [ ] Provide five patterns: Dots, Dense dots, Grid, Diagonal lines, Viber logo (slightly rotated, from `images/viber-logo.*`).
  - [ ] Provide a None option that shows the plain background.
  - [ ] Keep all patterns subtle (low contrast / low opacity).
* **Settings**:
  - [ ] Add a "Background pattern" choice (None, Dots, Dense dots, Grid, Diagonal lines, Viber logo) to the existing Settings dialog.
  - [ ] Show each pattern in the choice with a small sample.
  - [ ] Preview the selection on the open canvas immediately; revert to the stored pattern when the dialog is not confirmed.
  - [ ] Persist the selection across restarts (Java Preferences API); default Viber logo in the standalone application.
  - [ ] Expose the pattern on the canvas with None as default for embedding hosts.

## Out-of-Scope / Future Enhancements
* User-supplied images or custom patterns.
* Adjustable density, opacity, colour, or size of the patterns.
* Per-chat or per-conversation patterns.
* Dark-theme specific pattern variants.
* Patterns behind or inside message panes, and in the CLI or NetBeans module.

## Technical Context & Infrastructure
* **Development Toolchain**: Java, JavaFX (FXML, CSS), AtlantaFX, Maven, JUnit 5, TestFX, AssertJ
* **Target Systems/Platforms**: Standalone ViberFX desktop application (`ChatCanvas`, `SettingsDialog`, `ChatSettings`)
* **Project Reference Docs**:
  - Coding Standard: `project/coding_standard.md`
  - Development Framework: `project/development_framework.md`

### Keywords
- canvas
- background
- pattern
- settings
- javafx
- viber-logo
