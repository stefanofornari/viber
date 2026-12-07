# Implementation Notes: Prompt History (US-000085, US-000087)

## Design Decisions

### PromptHistory Service
- Singleton service managing in-memory history + disk persistence
- Uses `dev.dirs.directories.ProjectDirectories` for platform-appropriate user data directory
- Stores as JSON array in `prompt-history.json`
- Max 200 entries, FIFO eviction
- Skips blank/whitespace-only prompts
- Skips duplicate consecutive prompts
- Multi-line prompts stored as single entry (with newlines preserved)

### Integration Points
- `MainAppController.initialize()`: Initialize history service, load from disk
- `MainAppController.handleSend()`: Add prompt to history after sending
- `MainAppController.prompt.setOnKeyPressed()`: Add Ctrl+ArrowUp/Down handlers
- Application shutdown: Save history (via shutdown hook or explicit call)

### Key Implementation Details
- History position tracking for navigation (index into history list, -1 means "at end/new input")
- Ctrl+ArrowUp decrements position, Ctrl+ArrowDown increments
- Recalled prompt replaces TextArea content entirely
- Navigation only when prompt TextArea has focus
- Global history shared across all chat tabs
- Keep send, stop, and history shortcuts in one prompt key handler; focus loss only resets navigation.
- Store history under `ProjectDirectories.dataDir`, matching the logging configuration's data directory.

## Files to Create/Modify

### New Files
- `src/main/java/ste/ai/viber/cli/PromptHistory.java` - Service class
- `src/test/java/ste/ai/viber/cli/PromptHistoryTest.java` - Unit tests for service

### Modified Files
- `src/main/java/ste/ai/viber/cli/MainAppController.java` - Wire history service and keyboard navigation
- `src/test/java/ste/ai/viber/cli/MainAppControllerTest.java` - Integration tests for keyboard navigation

## Test Strategy

### PromptHistoryTest (Unit)
- Load from valid JSON file
- Save to JSON file
- Missing file -> empty history
- Corrupt file -> empty history
- Add prompt (non-blank, non-duplicate)
- Skip blank prompt
- Skip consecutive duplicate
- Allow non-consecutive duplicate
- Multi-line prompt as single entry
- FIFO limit at 200
- History shared across "tabs" (simulated by multiple calls)

### MainAppControllerTest (Integration)
- Ctrl+ArrowUp recalls previous prompt
- Ctrl+ArrowDown recalls newer prompt
- Boundary conditions (oldest/newest)
- Typing after recall doesn't modify history entry
- Navigation only works when prompt has focus
- Multi-line prompt recalled correctly
- New chat tab shares history
- History not in embeddable component (not tested here - separate component)
- History not in CLI/Dev Mode (not tested here - separate components)

## Dependencies
- `dev.dirs:directories:26` (already in pom.xml)
- `org.json:json:20220924` (already in pom.xml)