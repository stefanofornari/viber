# Implementation Notes

- Discovery and connection run off the JavaFX application thread; the default client discovery timeout is retained.
- A single discovered server connects automatically. Multiple servers are offered in a cancellable chooser; canceling and connection failures leave the existing built-in tools in place.
- The client library is consumed as `ste.uzzo.mcp:uzzo-mcp-client:0.0.0-SNAPSHOT`; its `McpSession` adapter keeps the client-specific provider behind an app-facing interface.

### Keywords
- mcp
- implementation-notes
- startup
