# Notes — US-000063

- Project logic lives in `ProjectInfo` (cli package), separate from the controller; the controller only renders it via `statusLine(ProjectInfo)`, which tests can call directly with a temp directory.
- Heading detection: a line starting with `# ` (hash + space) whose stripped text is not empty; blank `# ` headings are skipped, so a later non-blank heading still wins. `#NoSpace` and `##` lines are not level-1 headings.
- Any `IOException` while reading `overview.md` (missing, a directory, invalid UTF-8) falls back to the folder name, silently.
- Middle truncation uses the Label's `textOverrun="CENTER_ELLIPSIS"`; the full path is in a tooltip on the same label.
- The working directory is read from `user.dir` once, in `MainAppController.initialize`; the actors keep resolving `user.dir` on their own, untouched.

## Verification status
- 2026-12-30: full suite `mvn -o test` with JDK 26 (`/opt/zulu26.32.13`): BUILD SUCCESS, 552 tests, 0 failures, 0 errors (`ProjectInfoTest` 11, `MainAppControllerTest` 93). Story set to DONE.
- The build needs JDK 26 (`maven.compiler.release` 26, JavaFX 26.0.2); the default JDK 21 on `PATH` fails with "release version 26 not supported".
- The story was reworded to "base directory" to align with the [Projects scope](../../project/scope.md). Taking that directory from `--project` instead of `user.dir` belongs to the Projects stories, which will switch `MainAppController.initialize` to the shared base directory.
