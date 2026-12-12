# Implementation Notes

- `--mcp` is a `URI` option in `CLIOptions`, validated by `McpUrlConverter` (picocli `ITypeConverter`): only `http`/`https` URLs with a host are accepted. A rejected value surfaces as a picocli `ParameterException`, so `ViberApplication` prints the error and usage and exits with status 1, like any other invalid option.
- `McpStartup.connect(URI)` shares the registration path with `connect(DiscoveredServer)`; only the session factory differs. The URL connector is injectable (5-arg constructor) and defaults to `ServerToolProvider.of(url.toString())`.
- `MainAppController.startMcp()` replaces the direct `discoverMcpServers()` call at startup: it connects to `options.mcp()` when set, otherwise discovers. Reconnect still calls `discoverMcpServers()` and ignores `--mcp`.
- The connect logic is shared through `connectToMcpServer(serverName, connecting, onConnectionFailure)`. Only the `--mcp` path shows an error dialog on connection failure; discovered-server failures are still only logged.
- The status line shows the URL as the server name, since a server reached by URL has no advertised name.
- Grant-denied and registration-failed warnings are reused unchanged from the shared path, so no URL-specific test was added for them.
- Tests were written but not run in the authoring environment: the build needs SNAPSHOT artifacts not available there (lazyjava-maven-plugin, uzzo-llm, uzzo-workflow-kb, uzzo-workflow, uzzo-mcp-client, fx-radial-menu). `ServerToolProvider.of(String)` is assumed not to throw a checked exception.

### Keywords
- mcp
- implementation-notes
- command-line
- picocli
