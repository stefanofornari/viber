# Project Name: Viber — UzzoMCP tools (domain: mcp)
**Version:** 0.3.0

## Overall Description

The standalone ViberFX application connects to a UzzoMCP server and gives its tools to the LLM, using the UzzoMCP client library (`ste.uzzo.mcp.client`).

**Discovery** — at startup Viber looks for servers with the library's mDNS/DNS-SD discovery (default timeout, 3 seconds). With one server it connects to it; with several the user chooses one; with none, or if the choice is dismissed, Viber works as it does today. Discovery and connection never block the UI.

**Manual server** — the command-line option `--mcp <url>` tells Viber to connect to the given server instead of discovering one at startup. The value must be a full `http` or `https` URL (e.g. `http://localhost:8990/mcp`) and is used as given. A missing or invalid value is rejected at startup with an error and the usage, and Viber exits, as for other invalid options. With `--mcp`, startup discovery is skipped; Viber connects to the URL and registers exactly as with a discovered server. Because such a server has no advertised name, the status line shows the URL as the server name. If the connection fails, Viber shows an error and stays disconnected, with no fallback to discovery.

**Tools** — Viber has no built-in file tools: file access comes only from the server's tools, given to every LLM-backed actor (LangChain4j, Scope, Story, Code) while connected. AskTools and agent skills stay. When Viber has no server, the actors have no file tools.

**Registration** — after connecting and before the model runs, Viber registers as agent `Viber`, with the project base directory ([Projects scope](../project/scope.md)) as base directory, requesting `fs:rw:<base directory>`, `https:r:/` and `userinfo:r:/`. The user decides each grant and its lifetime in the server's dialog. A denied grant leaves Viber connected: it tells the user, and protected tools answer with errors.

**Maven builds** — the server's `Maven` tool (see the [UzzoMCP README](../../library/uzzo-mcp/README.md#the-maven-tool)) needs the session grant `process:e:mvn`. Viber requests it only when the user turned on the setting *Enable Maven builds* in the Settings panel (File > Settings); it is off by default and saved with the other user settings, so it applies to every project. When it is on, Viber adds `process:e:mvn` to the grants it requests at registration, on every connection (startup discovery, `--mcp`, the Connect dialog, reconnect); when it is off the request is unchanged. A change takes effect at the next registration, not in the current session. The server asks the user with only *Don't Allow* (default) and *This session*.
- Maven is optional: leaving it at *Don't Allow* shows no warning and is only logged. The "access denied" warning is about the other grants (`fs:rw`, `https:r`, `userinfo:r`) only.
- A server that does not know `process:e:mvn` refuses the whole registration. When the registration fails and its error names `process:e:mvn`, Viber shows the registration-failed warning with the message "The server does not support mvn", and stays connected like for any failed registration; the user can turn the setting off and reconnect. It does not retry without the grant.

**Server lost** — if a connected server stops, Viber shows an error and stays disconnected: prompts fail until the user reconnects or restarts Viber. It does not rediscover by itself.

**Reconnect** — a user action ends the current session, if any, and opens the connection dialog, then connects and registers again. If Viber is connected, the user confirms first; cancelling keeps the session. The reconnect icon is always shown and spins while Viber is discovering or connecting. Open conversations are kept.

**Connection dialog** — the dialog opened by Reconnect lets the user choose the server in one of two ways, selected with radio buttons:
- *Discovered*: the combo box of advertised servers, filled by discovery, which runs in the background with a progress indicator, as today.
- *URL*: a text field for a full `http` or `https` URL, with the same validation as `--mcp`. An invalid URL is flagged inline (red border and a short message) and the Connect button is disabled; no alert is shown.

The URL option is usable at once, without waiting for discovery. When Viber was started with `--mcp`, the dialog opens with URL selected and the field filled with that value; otherwise it opens with Discovered selected and an empty URL field. When discovery finds no server, or fails, the dialog says to enter a URL and switches to the URL option. The confirming button reads "Connect". A failed connection shows the existing error alert and leaves Viber disconnected. The startup chooser (several servers found) is unchanged.

**Status line** — extends the existing status line (US-000063) with the connected server's name, or an indication that there is none; it follows connection changes.

## In-Scope Capabilities
* **Connection**:
  - [ ] Discover servers at startup without blocking the UI
  - [ ] Connect automatically to the only server found
  - [ ] Let the user choose when several are found
  - [ ] Work without file tools when none is found or chosen
  - [ ] End the MCP session when Viber exits
* **Command line**:
  - [ ] `--mcp <url>` option, accepting only a full http(s) URL
  - [ ] Reject a missing or invalid URL at startup with an error and the usage
  - [ ] Skip startup discovery when `--mcp` is given
  - [ ] Connect to and register with the given URL without blocking the UI
  - [ ] Show an error and stay disconnected when the `--mcp` connection fails
* **Registration**:
  - [ ] Request read-write access to the project base directory
  - [ ] Request HTTPS access to any host
  - [ ] Request user-information access
  - [ ] Tell the user when a grant is denied or registration fails
* **Maven builds**:
  - [x] *Enable Maven builds* setting in the Settings panel, off by default, saved with the user settings
  - [x] Request `process:e:mvn` at registration when the setting is on, on every connection
  - [x] Apply a change of the setting at the next registration
  - [x] No warning when `process:e:mvn` is denied; log it
  - [x] Show "The server does not support mvn" when the registration fails because of `process:e:mvn`
* **Tools**:
  - [ ] Give the server's tools to the LangChain4j, Scope, Story and Code actors
  - [ ] No built-in `FileSystemTools`: file tools come only from the server
  - [ ] Show server tool calls and results as other tool calls are shown
* **Failure and recovery**:
  - [ ] Show an error when the server is lost and stay disconnected
  - [ ] Reconnect action that keeps open conversations
  - [ ] Reconnect icon always shown, confirming first when connected, and spinning while connecting
  - [ ] Connection dialog with a Discovered/URL choice
  - [ ] URL field validated as for `--mcp`, flagged inline, Connect disabled while invalid
  - [ ] URL option available while discovery runs; switch to it when nothing is found or discovery fails
  - [ ] URL field defaulting to the `--mcp` value, with URL selected, when given
* **UI**:
  - [ ] Server name, or none, in the status line
  - [ ] The `--mcp` URL as server name in the status line

## Out-of-Scope / Future Enhancements
* A `host:port` short form for `--mcp`
* Automatic reconnection to the `--mcp` server: the user does it through the dialog, where the URL is the default
* The URL option in the startup chooser (several servers found)
* A history or list of recently used URLs
* Falling back to discovery after a failed `--mcp` connection
* `--mcp` in ViberCLI mode (without `--gui`)
* More than one `--mcp` URL
* `ViberCLI`, `ViberNB`, the embeddable component and Dev Mode
* More than one server at a time
* Automatic rediscovery or reconnection
* Plain HTTP grants and configurable grants
* Remembering the chosen server or any entered URL across restarts: the only default is `--mcp`
* Human-in-the-middle policy for server tools (see US-000024 to US-000028); the server's own approvals apply
* HTTP authentication (UzzoMCP has none in v1)
* Changes to the UzzoMCP server
* Registering again when the Maven setting changes during a session (it would ask for all the grants again)
* Retrying the registration without `process:e:mvn` on a server that does not support it
* Per-project Maven setting, or a command-line option for it
* Showing whether Maven is enabled in the status line or elsewhere
* Checking or explaining the server's `tool-grants.json` entry for `MavenTools` (the tool call's error reports it)

## Technical Context & Infrastructure
* **Development Toolchain**: Java 21, JavaFX, Maven, picocli, LangChain4j, `langchain4j-mcp`, JmDNS, UzzoMCP client library
* **Target Systems/Platforms**: standalone ViberFX desktop application; UzzoMCP server on the same machine or reachable at the given URL
* **Prerequisite**: the UzzoMCP client library must be available as a Maven dependency
* **Constraints**:
  - LangChain4j rejects duplicate tool names, so server tools must not clash with AskTools or skill tools
  - `McpStartup.connect` takes a `DiscoveredServer`; connecting by URL needs an entry point from a URL (the client library offers `ServerToolProvider.of(String url)`)
  - Command-line options are parsed by picocli in `ste.ai.viber.cli.command.CLIOptions`
  - `uzz/library/uzzo-mcp/client-library.md` still names the old `com.uzzomcp.client` package
* **Project Reference Docs**:
  - Coding Standard: `uzz/project/coding_standard.md`
  - Development Framework: `uzz/project/development_framework.md`

### Keywords
* mcp
* uzzo-mcp
* discovery
* command-line
* tools
* registration
* network-grant
* userinfo-grant
* maven-grant
* process-grant
