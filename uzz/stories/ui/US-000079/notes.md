# Implementation Notes

- `AgentActorBase` throws `CancellationException` in `onIntermediateResponse`, `beforeToolExecution`, and `onToolExecuted` when cancelled (and catches it in `handleTokenStream` when `activeStream.isCancelled()`), preventing unstarted tools and follow-up model turns while ignoring late tool results.
- `QuestionsPaneManager.cancel()` completes pending question futures exceptionally with `CancellationException`, clears the pane, and removes it from its parent `Pane` so `MainAppController` restores the prompt layout.
- `ViberGUIAskTools.cancelPendingQuestions()` delegates to `QuestionsPaneManager.cancel()` on the FX thread, and `ScopeActor` / `StoryActor` invoke it from `onChatCancelled(Chat)`.
