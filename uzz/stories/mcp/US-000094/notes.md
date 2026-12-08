# Implementation Notes

- The MCP status line exposes an accessible icon button only while disconnected; pressing it reuses asynchronous discovery, server selection, connection, and registration.
- The button remains disabled for the full discovery/selection/connection attempt to prevent duplicate work, then becomes available again if the attempt leaves Viber disconnected.
- The MCP status and reconnect action are right-aligned in the status bar; the Feather rotate icon uses a compact size.
- Reconnection uses a session-disconnect path separate from application shutdown, so it can start discovery again without recreating or clearing open conversations.
- If discovery finds no server or the user cancels selection, the status remains disconnected and the reconnect action stays available.
