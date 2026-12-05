1. A newly selected agent receives the existing chat transcript, in order, as context on its first interaction with that chat. Its own chat memory handles subsequent turns.
2. Scope, Story, and Code switches keep the renderer's existing tabs intact and make the selected chat the target for subsequent prompts.
3. Prompts and agent responses are rendered by chat identity so switching tabs does not send messages to a different chat.
4. A new chat uses a fresh agent instance so its model memory cannot retain turns from another chat.
