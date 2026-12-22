# Implementation Notes

- The MCP status line exposes an accessible icon button always (small, 9px); pressing it reuses asynchronous discovery, server selection, connection, and registration.
- During discovery/selection/connection the button is not disabled: its icon spins (`RotateTransition` on the graphic, plus the `connecting` style class), and the controller ignores presses while an attempt is in progress. `setMcpBusy` is the single place that starts/stops it.
- Pressing it while connected first shows a non-blocking confirmation alert (`show`, not `showAndWait`, to keep TestFX usable); the session is only closed after OK.
- The MCP status and reconnect action are right-aligned in the status bar; the Feather rotate icon uses a compact size.
- Reconnection uses a session-disconnect path separate from application shutdown, so it can start discovery again without recreating or clearing open conversations.
- If discovery finds no server or the user cancels selection, the status remains disconnected and the reconnect action stays available.
- Reconnect opens the server dialog (`McpServerDialog`) at once, with a progress indicator and the server list and OK disabled; when discovery ends it lists the servers (first one selected, even if only one), or shows "No UzzoMCP servers found" / the discovery failure with only Cancel. Startup discovery is unchanged: silent, auto-connects to a single server, and uses the same dialog only for several.
- `McpServerDialog` replaces `ChoiceDialog` and loads `viber.css`, so its combo box gets Viber styles.
