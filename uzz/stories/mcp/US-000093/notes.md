# Implementation Notes

- Server loss is detected when the client reports `ServerUnavailableException` while listing or executing MCP tools. The client library has no asynchronous disconnect listener, so loss is surfaced on the next MCP operation.
- On loss, Viber reports an error, clears the active session, updates the status line, and does not start discovery. Session cleanup runs off the JavaFX thread.
- Once an MCP connection has succeeded, prompts are rejected while no session is active; the prompt and an inline error are retained in the chat. The initial no-server startup continues to use built-in tools.
- Ordinary tool errors do not mark the server disconnected. After an explicit reconnect, the active agent is refreshed so it uses the new provider and replays the selected chat history.

### Keywords
- mcp
- server-loss
- disconnection
- prompt-gating
