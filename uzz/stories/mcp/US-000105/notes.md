# Implementation Notes

- `McpServerDialog` has two constructors: `(owner)` is the startup chooser (discovered servers only, unchanged look, "Server:" label); `(owner, defaultUrl)` adds the Discovered/URL radio buttons and the URL field. Only Reconnect uses the second one.
- The dialog result is `McpServerDialog.Choice(server, url)`, exactly one of the two is set.
- URL validation reuses `McpUrlConverter` (same rule as `--mcp`). An empty field disables Connect without a message; a non-empty invalid value is flagged with the `danger` style class and an inline label.
- Discovery results never change the selected source, except "no server found" / "discovery failed", which select URL. Connect stays enabled according to the selected source only.
- The confirming button keeps `ButtonType.OK` (relabelled "Connect"), so existing lookups keep working. Tests that looked for the old "Server:" label use `McpServerDialog.HEADER_TEXT`.
- The controller connects to a chosen URL with `connectToMcpUrl`, which does not take the "in progress" guard (reconnect already holds it); startup `--mcp` goes through the guarded `connectToMcpServer(URI)`.
- Not verified by running: tests written without a build environment; run `mvn test`.
