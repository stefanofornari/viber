# Project Name: Viber — Projects (domain: project)
**Version:** 0.1.0

## Overall Description

This domain collects how Viber deals with projects: what a project is for Viber, how the project to work on is chosen, and which parts of Viber depend on it. Other domains reference this one instead of redefining these notions.

### What a project is

A **project** is a directory on the local file system, the project's **base directory**. Viber works on exactly one project per run. A project may contain a Uzzo knowledge base under `uzz/`; when it does, Viber reads project information from it:
- **Project name** — the first non-blank level-1 heading of `uzz/project/overview.md`; when the file is missing, unreadable or has no such heading, the name of the base directory's folder (see the status line in the [UI scope](../ui/scope.md), US-000063).
- **User stories** — the stories under `uzz/stories` (see the Uzzo menu stories, US-000106 to US-000111).

A project without `uzz/` is still a valid project: the parts that read the knowledge base keep their current fallbacks.

### Choosing the project

The base directory is decided once at startup and does not change during the run.

- **Command line** — the option `--project <dir>` sets the base directory, in both GUI (`--gui`) and CLI mode. A relative path is resolved against the directory Viber was started in and normalized to an absolute path.
- **Default** — without `--project`, the base directory is the JVM working directory (`user.dir`), which the `bin/viber` launcher sets to the shell's current directory. Behaviour without the option is unchanged.
- **Validation** — a missing value, or a path that does not exist or is not a directory, is rejected like other invalid options: an error naming the path and the usage are printed to stderr and Viber exits with a non-zero status, before any window, discovery or MCP connection starts.

### What depends on the project

Every part of Viber that needs a project directory uses the base directory, never `user.dir` directly:
- **MCP registration** — the agent's base directory and the `fs:rw:<base directory>` grant, at startup, with `--mcp` and on reconnect ([UzzoMCP scope](../mcp/scope.md), US-000090).
- **File access** — Viber has no built-in file tools: the LLM reaches the project's files only through the MCP server's tools, within the `fs:rw:<base directory>` grant ([UzzoMCP scope](../mcp/scope.md)).
- **Status line** — project name and base directory path.
- **About dialog** — the project it reports.
- **User stories** — story search and new-story saving under `uzz/stories` of the base directory.

This replaces the rule in the UI scope and US-000063 that the working directory is always `user.dir` and is not configurable.

## In-Scope Capabilities
* **Project selection**:
  - [ ] `--project <dir>` option in GUI and CLI mode
  - [ ] Resolve a relative path against the start directory and normalize it to an absolute path
  - [ ] Reject a missing value, a non-existent path or a non-directory with an error and the usage, and exit non-zero before startup
  - [ ] Default to `user.dir` when the option is absent
* **Base directory**:
  - [ ] A single base directory, decided at startup and shared by all components
  - [ ] MCP registration uses it as base directory and in the `fs:rw:` grant
* **Project information**:
  - [ ] Status line shows the project name and path of the base directory
  - [ ] About dialog uses the base directory
  - [ ] Story search and new-story saving use `uzz/stories` under the base directory

## Out-of-Scope / Future Enhancements
* Opening or switching project while Viber runs (e.g. a Project menu)
* Remembering the last or recent projects across restarts
* More than one project at a time
* Initializing a Uzzo knowledge base in a project without `uzz/` (`uzzo-init`)
* Per-project settings (actor, model, MCP server) stored in the project
* Creating the base directory when it does not exist
* Requiring a `uzz/` knowledge base for a directory to be a valid project
* Changing the JVM `user.dir` or the process working directory
* Prompt history and other per-user settings, which stay user-level
* `ViberNB`, the embeddable component and Dev Mode

## Technical Context & Infrastructure
* **Development Toolchain**: Java 21, JavaFX, Maven, picocli, LangChain4j, UzzoMCP client library
* **Target Systems/Platforms**: standalone ViberFX application and ViberCLI
* **Constraints**:
  - Options are parsed by picocli in `ste.ai.viber.cli.command.CLIOptions`, next to `--mcp`
  - `user.dir` is read today in `McpStartup`, `MainCommand`, `ViberApplication`, `MainAppController` (status line, About, stories root); these must take the base directory instead. The `FileSystemTools` uses in `MainCommand`, `ViberApplication` and `ScopeActor`/`StoryActor`/`CodingActor` are removed rather than rewired
  - `ProjectInfo` (status line) already models the project name and directory and is a natural home for the base directory
* **Related**: [UzzoMCP scope](../mcp/scope.md), [UI scope](../ui/scope.md), US-000063, US-000090, US-000103, US-000106 to US-000111
* **Project Reference Docs**:
  - Coding Standard: `uzz/project/coding_standard.md`
  - Development Framework: `uzz/project/development_framework.md`

### Keywords
- project
- project-directory
- base-directory
- command-line
- --project
- user.dir
- project-name
- mcp-registration
- status-line
