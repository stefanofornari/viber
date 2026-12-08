# Implementation Notes

- MCP tools flow through the existing `AgentActorBase` message callback, which emits the same invocation, result, and error message types used by other tools.
- `ChatPaneController` already renders those message types through the shared tool pane, including marking failed calls. No MCP-specific renderer is needed.
- Added actor-level coverage for successful MCP invocations/results and MCP tool failures; existing renderer tests cover the corresponding shared UI presentation.

### Keywords
- mcp
- tool-rendering
- chat-messages
