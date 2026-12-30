# Project Overview

## Identity

- **Name**: Viber
- **Version**: 0.0-SNAPSHOT (`ste.ai:viber`)
- **Summary**: Viber is a conversational data model and set of user interfaces (JavaFX, CLI, NetBeans) for interacting with an LLM. It is the desktop front end of the Uzzo workflow (scope, story, code), with human-in-the-middle tool execution and UzzoMCP integration. See `stories/scope.md`.

## Team & Roles

| Person | Role | Responsibilities |
|--------|------|------------------|
| Stefano Fornari | [ROLE] | [RESPONSIBILITIES] |

## Timeline

- **Start**: [YYYY-MM-DD]
- **Milestones**:
  - [MILESTONE] — [YYYY-MM-DD]

## Repositories

- [viber](https://github.com/stefanofornari/viber) — main source repository

## Architecture

Viber–Actor conversation pattern: a conversation is a sequence of chats, each a sequence of messages. User-facing modules (ViberFX, ViberCLI, ViberNB) render the conversation; actor modules (STDIOActor, LangChain4jActor, Scope/Story/Coding actors) talk to the counterpart. See `stories/scope.md` for details.

### Keywords
- project
- overview
- viber
- architecture
- repositories
