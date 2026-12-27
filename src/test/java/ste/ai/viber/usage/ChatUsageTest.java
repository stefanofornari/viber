package ste.ai.viber.usage;

import static org.assertj.core.api.BDDAssertions.then;

import dev.langchain4j.model.output.TokenUsage;
import java.util.concurrent.atomic.AtomicBoolean;
import javafx.application.Platform;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;
import org.testfx.util.WaitForAsyncUtils;
import ste.llm.chat.model.Chat;
import ste.llm.chat.model.ChatTokenUsage;
import ste.llm.chat.model.PromptMessage;

class ChatUsageTest extends ApplicationTest {

    private static final ContextWindows WINDOWS = new ContextWindows("/ste/ai/viber/usage/test_models.json");

    @Override
    public void start(Stage stage) {
    }

    private ChatUsage usageOf(final Chat chat) throws Exception {
        return WaitForAsyncUtils.waitFor(WaitForAsyncUtils.asyncFx(() -> new ChatUsage(chat, WINDOWS)));
    }

    private void addFromWorker(final Chat chat, final TokenUsage usage) throws Exception {
        final Thread worker = new Thread(() -> {
            // as the actor does: sum the usage, the context is the last input
            final TokenUsage total = TokenUsage.sum(chat.tokenUsage(), usage);
            chat.tokenUsage(new ChatTokenUsage(total.inputTokenCount(), total.outputTokenCount(),
                total.totalTokenCount(), usage.inputTokenCount()));
        });
        worker.start();
        worker.join();
        WaitForAsyncUtils.waitForFxEvents();
    }

    @Test
    void chat_without_usage() throws Exception {
        final ChatUsage usage = usageOf(new Chat(new PromptMessage("hi")));

        then(usage.contextValue()).isEqualTo("0 tokens");
        then(usage.inputValue()).isEqualTo("In: 0 tokens");
        then(usage.outputValue()).isEqualTo("Out: 0 tokens");
        then(usage.contextLimit()).isNull();
        then(usage.contextFraction()).isEqualTo(-1.0);
    }

    @Test
    void known_limit_shows_percentage() throws Exception {
        final Chat chat = new Chat(new PromptMessage("hi"));
        chat.modelName("gpt-4o");
        final ChatUsage usage = usageOf(chat);

        addFromWorker(chat, new TokenUsage(12300, 4100, 16400));
        addFromWorker(chat, new TokenUsage(42000, 0, 42000));

        then(usage.contextValue()).isEqualTo("42K tokens");
        then(usage.inputValue()).isEqualTo("In: 54.3K tokens");
        then(usage.outputValue()).isEqualTo("Out: 4.1K tokens");
        then(usage.contextText()).isEqualTo("42K / 128K tokens (33%)");
        then(usage.contextFraction()).isCloseTo(42000.0 / 128000, org.assertj.core.data.Offset.offset(1e-9));
        then(usage.details()).contains("54300", "4100", "58400", "42000", "128000");
    }

    @Test
    void unknown_limit_shows_raw_context() throws Exception {
        final Chat chat = new Chat(new PromptMessage("hi"));
        chat.modelName("my-local-model");
        final ChatUsage usage = usageOf(chat);

        addFromWorker(chat, new TokenUsage(42000, 10, 42010));

        then(usage.contextValue()).isEqualTo("42K tokens");
        then(usage.outputValue()).isEqualTo("Out: 10 tokens");
        then(usage.contextText()).isEqualTo("42K tokens");
        then(usage.contextFraction()).isEqualTo(-1.0);
    }

    @Test
    void consumption_above_the_limit_is_capped() throws Exception {
        final Chat chat = new Chat(new PromptMessage("hi"));
        chat.modelName("gpt-4o");
        final ChatUsage usage = usageOf(chat);

        addFromWorker(chat, new TokenUsage(150000, 0, 150000));

        then(usage.contextFraction()).isEqualTo(1.0);
    }

    @Test
    void properties_change_on_the_fx_thread() throws Exception {
        final Chat chat = new Chat(new PromptMessage("hi"));
        final ChatUsage usage = usageOf(chat);
        final AtomicBoolean onFx = new AtomicBoolean();
        WaitForAsyncUtils.asyncFx(() -> usage.contextValueProperty().addListener((o, a, b) -> onFx.set(Platform.isFxApplicationThread())));
        WaitForAsyncUtils.waitForFxEvents();

        addFromWorker(chat, new TokenUsage(1, 1, 2));

        then(onFx).isTrue();
    }

    @Test
    void dispose_stops_following_the_chat() throws Exception {
        final Chat chat = new Chat(new PromptMessage("hi"));
        final ChatUsage usage = usageOf(chat);

        WaitForAsyncUtils.asyncFx(usage::dispose);
        WaitForAsyncUtils.waitForFxEvents();
        addFromWorker(chat, new TokenUsage(5, 5, 10));

        then(usage.contextTokens()).isZero();
        then(usage.inputTokens()).isZero();
    }
}
