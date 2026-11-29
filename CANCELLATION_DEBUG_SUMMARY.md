# Cancellation Message Debug Summary

## Problem
When user cancels a chat (ESC → "stop conversation"), the interruption message "- INTERRUPTED BY THE USER -" is NOT appearing in the chat UI, even though:
- The callback mechanism exists (`messageCallbacks` map)
- The message is added to the chat model (`chat.addMessage()`)
- Debug printouts were added to trace the flow

## Current Implementation Flow

### Expected Sequence:
1. `MainAppController.handleEscapeStopRequest()` → shows confirmation dialog
2. User clicks "stop conversation" → `alert.setOnHidden()` calls `cancellable.cancel(chat)`
3. `AgentActorBase.cancel(chat)`:
   - Iterates `activeStreams` for chat, calls `activeStream.cancel()`
   - If cancelled → calls `onChatCancelled(chat)`
4. `ScopeActor.onChatCancelled(chat)` / `StoryActor.onChatCancelled(chat)`:
   - Calls `guiAskTools.cancelPendingQuestions()`
   - Creates `ToolExecutionMessage("- INTERRUPTED BY THE USER -")`
   - Calls `renderCancellationMessage(chat, msg)`
5. `AgentActorBase.renderCancellationMessage(chat, message)`:
   - `chat.addMessage(message)` - adds to model
   - `messageCallbacks.get(chat)` - looks up callback
   - `callback.accept(message)` → `GUIRenderer.render()` → `ChatPaneController.appendMessage()` → UI

## Debug Instrumentation Added

All key methods now have `System.out.println("[CANCEL] ...")` output:

### AgentActorBase.chat()
- Logs when chat starts, stores callback in `messageCallbacks.put(chat, onMessage)`
- Logs map size before/after

### AgentActorBase.cancel()
- Logs map sizes, calls `onChatCancelled`

### ScopeActor/StoryActor.onChatCancelled()
- Logs entry, creates message, calls `renderCancellationMessage`

### AgentActorBase.renderCancellationMessage()
- Logs chat/message, map sizes
- Tries primary: `messageCallbacks.get(chat)`
- Fallback: `activeStreams.computeIfPresent(chat, ...)`
- Dumps all keys if not found

## Key Questions for Debug Output

When you reproduce, check console for:

1. **Is `chat()` called before cancellation?**
   - Should see: `[CANCEL] chat() started for chat=...`
   - Should see: `[CANCEL] Stored callback for chat=..., size now=1`

2. **Is `cancel()` finding the callback?**
   - Should see: `[CANCEL] cancel() called for chat=...`
   - Should see: `[CANCEL] messageCallbacks size=1, activeStreams size=1`

3. **Is `renderCancellationMessage` finding the callback?**
   - Should see: `[CANCEL] Found callback in messageCallbacks, rendering`
   
   OR if not:
   - `[CANCEL] No callback in messageCallbacks, trying activeStreams`
   - `[CANCEL] Available messageCallbacks keys: [...]`
   - `[CANCEL] Available activeStreams keys: [...]`

## Possible Root Causes

| Symptom | Likely Cause |
|---------|--------------|
| Callback missing in `messageCallbacks` | `chat()` finally block ran (chat completed) before cancellation |
| Chat object different reference | `conversation.selectedChat()` returns different `Chat` instance than stored |
| Callback found but UI not updating | `GUIRenderer.render()` not on FX thread, or `ChatPaneController` not rendering `ToolExecutionMessage` |
| `activeStreams` empty | Stream already finished/cleaned up |

## Next Steps for New Session

1. **Run app, trigger cancellation, capture full console output**
2. **Compare the `chat` object identity** in:
   - `chat()` storage: `messageCallbacks.put(chat, ...)`
   - `cancel()` lookup: `activeStreams.computeIfPresent(chat, ...)`
   - `renderCancellationMessage`: `messageCallbacks.get(chat)`
3. **Check if `chat()` finally block executes before `cancel()`** (race condition)
4. **Verify `GUIRenderer.render(ToolExecutionMessage)` works** - test by manually adding a `ToolExecutionMessage` to a chat
5. **If chat reference differs**: Use `conversation.chats()` to find matching chat by ID instead of reference equality

## Files Modified (Debug Only)
- `src/main/java/ste/ai/viber/actor/AgentActorBase.java` - Added logging in `chat()`, `cancel()`, `renderCancellationMessage()`
- `src/main/java/ste/ai/viber/actor/ScopeActor.java` - Added logging in `onChatCancelled()`
- `src/main/java/ste/ai/viber/actor/StoryActor.java` - Added logging in `onChatCancelled()`

## Compilation
```bash
cd /home/ste/Projects/viber
JAVA_HOME=/opt/graalvm-jdk-25.0.1+8.1 mvn compile -Djavafx.sdk=/opt/javafx-sdk-26.0.2
```

Run with Java 25 + JavaFX 26.0.2 (available at `/opt/graalvm-jdk-25.0.1+8.1` and `/opt/javafx-sdk-26.0.2`).