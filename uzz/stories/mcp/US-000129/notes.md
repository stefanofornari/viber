# US-000129 — Notes

## Design
- `cli.McpSettings` keeps the setting in `mcp.properties` in the Viber configuration folder (`SettingsFile`, like `ChatSettings`), key `maven.builds`, default `false`. It is a separate file because the setting is about the MCP connection, not chats.
- `SettingsDialog` has a new "MCP server" section with the *Enable Maven builds* check box (style class `maven-builds-check-box`) and a hint "Applies from the next connection to the server"; `apply()` saves it. The dialog now takes the `McpSettings` as a constructor argument.
- `McpStartup.mavenBuilds(BooleanSupplier)` tells whether to add `process:e:mvn` (`McpStartup.MAVEN_GRANT`); it is read at each registration, so every connection path (discovery, `--mcp`, Connect dialog, reconnect) and the next registration after a change use the current value. `MainAppController` passes `mcpSettings::mavenBuilds`.

## Tests
`McpSettingsTest` (2), `SettingsDialogTest` (3 new), `McpStartupTest` (3 new: requested when on, not when off, read at each registration).
