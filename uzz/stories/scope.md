# Viber Scope Overview

## Project Name
- Viber

## Version
- 0.0.0-SNAPSHOT

## Group ID / Artifact ID
- ste.ai:viber

## Overall Description

Viber is a conversational data model for interacting with an LLM. It defines how a Viber conversation is conducted and the data model behind it, delegating real interaction with the user and with the LLM to external modules.

The model is built around a `Viber`-`Actor` conversation pattern. A conversation is a sequence of `chat`s, where each `chat` is a sequence of related `message`s. A typical example is the interaction between a user and an LLM: the user starts the conversation by submitting a prompt, playing the `Viber` role; the LLM answers, playing the `Actor` role. These are conventional names — the same actor can potentially play as `Viber` in some conversations and as `Actor` in others.

Viber provides the following submodules for different types of user interaction:

- **ViberFX** — JavaFX UI, including a standalone desktop GUI application and an embeddable component for host applications
- **ViberNB** — NetBeans Module built on top of ViberFX
- **ViberCLI** — Terminal/CLI user interface

Viber provides the following submodules to interact with the chat counterpart (e.g., an LLM):

- **STDIOActor** — writes messages from the counterpart to `stdout` and reads messages to return from `stdin`
- **LangChain4jActor** — interacts with a LangChain4j model

Viber provides an interactive tool execution framework that classifies tool methods by risk policy and supports human-in-the-middle approval flows in both CLI and JavaFX GUI modes.

### Conversations and Chats

A conversation is a sequence of `chat`s. Each `chat` is a sequence of `message`s that are related in some way. Visually, a conversation can be thought of as chats that develop left to right, while each chat develops top to bottom.

For example, a user can start a chat to develop two features of a product: feature A and feature B. The developer starts the conversation by providing an overview of both features and confirming the requirements with the LLM. They then start implementing feature A, which requires the user to provide the prompt and a number of back-and-forth exchanges until the feature is done. When feature A is complete, they start implementing feature B. This conversation is made of three chats:

1. The requirements definition session
2. Implementation of feature A
3. Implementation of feature B

### Messages

A message is any exchange between the two actors chatting. It can be of different types, for instance:

- **prompt** — usually text or image
- **reply** — usually text or markdown
- **thought** — usually text
- **tool execution request** — tool's name and arguments
- **tool execution response** — tool's output

## In-Scope Capabilities

- Conversation / Chat / Message model implementation
- Model persistence
- UI to represent a conversation as text and in a JavaFX control
- [Chat UI feature scope: scrolling and radial phase selector](ui/scope.md)
- [Scoping phase feature scope](scope/scope.md)
- [Story generation phase feature scope](story/scope.md)
- [UserStoryEditor JavaFX control feature scope](storyeditor/scope.md)
- [UzzoMCP tools feature scope](mcp/scope.md)
- JavaFX component for embedding Viber in host JavaFX applications
- Standalone ViberFX desktop GUI application for LLM interaction (defaults to FXActor, menu-selectable LangChain4jActor)
  - Standalone application entry point with visible main window
  - GUI input area for sending prompts
  - New Chat action in GUI
  - Actor selection menu
- `ViberCLI` terminal interface
- `STDIOActor` for standard input/output interaction
- `LangChain4jActor` for LangChain4j integration
- Interactive tool execution policy with `InteractionMode` (`ASK`, `AGENT`, `INTERACTIVE`)
- `@ToolPolicy` classification for tool methods (`READONLY`, `READWRITE`, `INTERACTIVE`, `UNKNOWN`)
- Generic `HumanInTheMiddleWrapper` for intercepting tool execution based on policy and mode
- Human-in-the-middle confirmation flows in both CLI and JavaFX GUI for `READWRITE`/`UNKNOWN` tools in `INTERACTIVE` mode
- Wiring of existing filesystem tools into the policy-enabled execution path
- `ViberNB` NetBeans module (post-MVP, after the pure JavaFX MVP is complete)

## Out-of-Scope / Future Enhancements

- LLM actor implementations beyond `STDIOActor` and `LangChain4jActor`
- LLM-specific features
- New filesystem tools beyond the existing `FileSystemTools` set
- NetBeans-specific tool UI integration (deferred to `ViberNB` post-MVP)

## Technical Context & Infrastructure

- **Development Toolchain**: Java 26, JavaFX 26.0.2, LangChain4j 1.24.0, PicoCLI, CommonsFX, AtlantaFX, Maven, JUnit 5, TestFX, AssertJ, headless test execution, TDD-oriented workflow, Byte Buddy (versions are defined by `pom.xml`)
- **Target Systems/Platforms**: JavaFX desktop applications, terminal application (`ViberCLI`), host applications embedding the component, NetBeans (`ViberNB`)
- **Project Reference Docs**:
  - Coding Standard: `uzz/project/coding_standard.md`
  - Development Framework: `uzz/project/development_framework.md`

## Technical Constraints

These apply to every user story in their area.

### General

- Follow the coding standard and the TDD workflow of the development framework
- Prefer immutable data and explicit types in the core model
- Keep UI construction separate from business logic; use FXML descriptors whenever practical
- Keep reusable logic (e.g. rendering) independent of any specific UI framework
- UI parts meant for embedding are reusable, do not hard-code provider-specific behaviour, and leave window control to the host application

### JavaFX UI

- AtlantaFX styles are applied as the user agent stylesheet (`Application.setUserAgentStylesheet`) before any scene is shown
- Colors come from CSS custom properties in `viber.css`; no hardcoded colors or fonts in Java code
- The radial menu is `com.github.stefanofornari:fx-radial-menu` (see `uzz/library/fx-radial-menu`)
- `FXActor` is the default actor at startup; `LangChain4jActor` defaults come from `CLIOptions`
- The GUI is an alternative to `ViberCLI`, which remains available
- Status line and About dialog belong to the standalone `MainAppWindow` only, not to the embeddable component, Dev Mode window, `ViberNB` or `ViberCLI`
- The conversation renderer is shared by the standalone application and the embeddable component

### CLI

- Keep parsing logic isolated from UI construction
- `--gui` is optional, queryable from the parsed options, replaces `--dev` and `--fx-render`, and does not interfere with the other flags (`--show-log`, `--echo`, `--key`, `--endpoint`, `--model`, `--system-prompt`)

### Dev Mode

- The dev window reuses the existing `GUIRenderer`, embeds its root node and creates no additional `Stage`
- It opens only after the main window is showing, adjacent to it, with both windows centered on screen
- JSON parsing errors are reported through `fxActor.addError()`, as in `DevModeController.handleAddToolInvocation()`

### Actors and Tools

- Tool policy builds on the `@ToolPolicy` annotation and the `AbstractTool.humanInTheMiddle()` hook
- `AskTools` methods are annotated `@ToolPolicy(INTERACTIVE)`

### Scope, Story and Coding Phases

- They build on the uzzo-workflow agents and the `Chat`/`Message` model, each with its own system prompt
- The scoping and story generation phases are visually distinct from general chat
- Story generation requires a scope document; later phases build on the generated story files

### UserStoryEditor

- A JavaFX control with FXML layout, controller and JavaFX-property model, isolated in its own package
- Java NIO for files, `javafx-markdown-preview` for the preview
- Hosted only in `DevModeWindow` with `FXActor`; no wiring into the chat flow or other actors

## Delivery Phases

- Stories are MVP unless listed here
- **Post-MVP**: US-000009 (NetBeans module, after the pure JavaFX MVP), US-000013, US-000020, US-000022, US-000024, US-000025, US-000026, US-000028, US-000029
