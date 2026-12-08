# Implementation Notes

- Expose the connected session's `ToolProvider` and add it to each LLM actor only while a session is active.
- Preserve `AskTools` and Uzzo's built-in skill provider; omit `FileSystemTools` for connected actors.
- Filter MCP tools colliding with AskTools or `activate_skill`, and log each conflicting tool name once per provider.
- Keep `MainAppController.defaultTools()` unchanged because Dev Mode also uses it.
