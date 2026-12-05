package ste.ai.viber.actor;

import dev.langchain4j.service.TokenStream;
import org.junit.jupiter.api.Test;
import ste.llm.chat.model.Chat;
import ste.llm.chat.model.PromptMessage;
import ste.llm.chat.model.ReplyMessage;

import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenThrownBy;

class AgentActorBaseTest {

    @Test
    void first_interaction_with_existing_chat_receives_prior_history_as_context() {
        Chat chat = new Chat(new PromptMessage("scope request"));
        chat.addMessage(new ReplyMessage("scope response"));
        chat.addMessage(new PromptMessage("continue with implementation"));
        CapturingActor actor = new CapturingActor();

        thenThrownBy(() -> actor.chat(chat, ignored -> {}))
            .isInstanceOf(PromptCaptured.class);

        then(actor.userMessage)
            .contains("scope request")
            .contains("scope response")
            .contains("continue with implementation");
        then(actor.userMessage.indexOf("scope request"))
            .isLessThan(actor.userMessage.indexOf("scope response"));
        then(actor.userMessage.indexOf("scope response"))
            .isLessThan(actor.userMessage.indexOf("continue with implementation"));
    }

    @Test
    void later_interaction_with_same_chat_uses_actor_memory_without_replaying_transcript() {
        Chat chat = new Chat(new PromptMessage("scope request"));
        CapturingActor actor = new CapturingActor();

        thenThrownBy(() -> actor.chat(chat, ignored -> {}))
            .isInstanceOf(PromptCaptured.class);

        chat.addMessage(new ReplyMessage("scope response"));
        chat.addMessage(new PromptMessage("follow-up"));
        thenThrownBy(() -> actor.chat(chat, ignored -> {}))
            .isInstanceOf(PromptCaptured.class);

        then(actor.userMessage).isEqualTo("follow-up");
    }

    @Test
    void first_interaction_with_new_chat_uses_the_prompt_without_added_history() {
        Chat chat = new Chat(new PromptMessage("start a new task"));
        CapturingActor actor = new CapturingActor();

        thenThrownBy(() -> actor.chat(chat, ignored -> {}))
            .isInstanceOf(PromptCaptured.class);

        then(actor.userMessage).isEqualTo("start a new task");
    }

    private static final class CapturingActor extends AgentActorBase {
        private String userMessage;

        @Override
        protected TokenStream createTokenStream(String userMessage) {
            this.userMessage = userMessage;
            throw new PromptCaptured();
        }
    }

    private static final class PromptCaptured extends RuntimeException {
    }
}
