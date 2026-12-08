# Implementation Notes

- Add a compact MCP status label to the existing status line without changing the project name or working-directory values.
- Show the discovered server name when its session connects; show `MCP: None` initially and after session teardown.
- US-000093 remains responsible for detecting server loss and transitioning the connection state to disconnected.
- The working-directory label displays the path directly, preserving useful path visibility beside the added MCP status and reconnect button; the tooltip retains the full path.
