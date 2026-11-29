package ste.ai.viber.actor;

import ste.llm.chat.model.Chat;

/**
 * An actor that can stop an in-progress interaction for a chat.
 */
public interface CancellableActor extends Actor {

    /**
     * Requests cancellation of the interaction for the given chat.
     *
     * @param chat the chat to stop
     * @return true if an active interaction was stopped
     */
    boolean cancel(Chat chat);
}
