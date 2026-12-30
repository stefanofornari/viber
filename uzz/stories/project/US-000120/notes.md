# Notes — US-000120

- `McpStartup(Path baseDirectory)` replaces the no-argument constructor that read `user.dir`; `baseDirectory()` exposes the normalized directory used in `registerAgent` and in the `fs:rw:` grant.
- `MainAppController.mcpStartup()` creates it lazily from the controller's base directory, so discovered servers, `--mcp` and reconnect all register on the project; tests still inject their own handler with `mcpStartup(McpStartup)`.
- The injectable test constructors keep their working-directory supplier; the three-argument one still defaults to `user.dir` and is used only by tests.

## Verification
- 2026-12-30, JDK 26: `McpStartupTest.base_directory_is_the_given_project_directory_normalized` and `MainAppControllerTest` (registration on `--project`, default to `user.dir`) pass; existing registration tests cover the `fs:rw:<base directory>` request. Full suite result as in US-000119.

### Keywords
- project
- mcp
- registration
- base-directory
