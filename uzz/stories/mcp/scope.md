# Project Name: Viber — UzzoMCP tools (domain: mcp)
**Version:** 0.1.0

## Overall Description

The standalone ViberFX application connects to a UzzoMCP server and gives its tools to the LLM, using the UzzoMCP client library (`ste.uzzo.mcp.client`).

**Discovery** — at startup Viber looks for servers with the library's mDNS/DNS-SD discovery (default timeout, 3 seconds). With one server it connects to it; with several the user chooses one; with none, or if the choice is dismissed, Viber works as it does today. Discovery and connection never block the UI.

**Tools** — while connected, the server's tools replace Viber's built-in `FileSystemTools` in every LLM-backed actor (LangChain4j, Scope, Story, Code). AskTools and agent skills stay. When Viber has no server from the start, the built-in tools are used.

**Registration** — after connecting and before the model runs, Viber registers as agent `Viber`, with the working directory (`user.dir`) as base directory, requesting `fs:rw:<working directory>`. The user decides the grant and its lifetime in the server's dialog. A denied grant leaves Viber connected: it tells the user, and protected tools answer with errors.

**Server lost** — if a connected server stops, Viber shows an error and stays disconnected: prompts fail until the user reconnects or restarts Viber. It does not fall back to the built-in tools and does not rediscover by itself.

**Reconnect** — a user action ends the current session, if any, and runs discovery, selection and registration again. Open conversations are kept.

**Status line** — extends the existing status line (US-000063) with the connected server's name, or an indication that there is none; it follows connection changes.

## In-Scope Capabilities
* **Connection**:
  - [ ] Discover servers at startup without blocking the UI
  - [ ] Connect automatically to the only server found
  - [ ] Let the user choose when several are found
  - [ ] Work with built-in tools when none is found or chosen
  - [ ] End the MCP session when Viber exits
* **Registration**:
  - [ ] Request read-write access to the working directory
  - [ ] Tell the user when the grant is denied or registration fails
* **Tools**:
  - [ ] Give the server's tools to the LangChain4j, Scope, Story and Code actors
  - [ ] Replace the built-in `FileSystemTools` while connected
  - [ ] Show server tool calls and results as other tool calls are shown
* **Failure and recovery**:
  - [ ] Show an error when the server is lost and stay disconnected
  - [ ] Reconnect action that keeps open conversations
* **UI**:
  - [ ] Server name, or none, in the status line

## Out-of-Scope / Future Enhancements
* Manual server URL (networks that block multicast cannot connect)
* `ViberCLI`, `ViberNB`, the embeddable component and Dev Mode
* More than one server at a time
* Automatic rediscovery or reconnection
* Network grants (`http`, `https`) and configurable grants
* Remembering the chosen server across restarts
* Human-in-the-middle policy for server tools (see US-000024 to US-000028); the server's own approvals apply
* HTTP authentication (UzzoMCP has none in v1)
* Changes to the UzzoMCP server

## Technical Context & Infrastructure
* **Development Toolchain**: Java 21, JavaFX, Maven, LangChain4j, `langchain4j-mcp`, JmDNS, UzzoMCP client library
* **Target Systems/Platforms**: standalone ViberFX desktop application; UzzoMCP server on the same machine
* **Prerequisite**: the UzzoMCP client library must be available as a Maven dependency
* **Constraints**:
  - LangChain4j rejects duplicate tool names, so server tools must not clash with AskTools or skill tools
  - `uzz/library/uzzo-mcp/client-library.md` still names the old `com.uzzomcp.client` package
* **Project Reference Docs**:
  - Coding Standard: `uzz/project/coding_standard.md`
  - Development Framework: `uzz/project/development_framework.md`
