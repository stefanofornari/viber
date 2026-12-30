# Notes — US-000119

- `--project <dir>` is a picocli option in `CLIOptions` with `ProjectDirectoryConverter`: `Path.of(value).toAbsolutePath().normalize()` (relative values resolve against `user.dir`, which `bin/viber` sets to the start directory), then `Files.isDirectory`. A failure throws `TypeConversionException`, so the existing parse error handling in `ViberApplication` prints the message and usage and exits 1 before any window or MCP work; a missing value is rejected by picocli itself.
- `CLIOptions.project()` is the single source of the base directory: the option value or `user.dir`, always absolute and normalized.
- `MainAppController.initialize` keeps it in `baseDirectory` (from `new CLIOptions().project()` when options are null, as in tests) and uses it for the status line (`ProjectInfo`), the About dialog and `storiesRoot()` (`uzz/stories` under it); it no longer reads `user.dir`.
- The status line label keeps its `#workingDirectory` fx:id to avoid touching FXML and tests unrelated to this story.

## Verification
- 2026-12-30, JDK 26 (`/opt/zulu26.32.13`): new tests in `MainCommandTest` (default, absolute, relative, missing, file, missing value) and `MainAppControllerTest` (status line, stories root) pass. Full suite: 563 tests, 1 failure in `ChatCanvasTest.newest_on_top_shows_an_up_marker_at_the_top_when_scrolled_away`, which also fails on the code without these changes and passes when run alone (pre-existing, timing-dependent).

### Keywords
- project
- command-line
- base-directory
