package ste.ai.viber.usage;

import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyDoubleProperty;
import javafx.beans.property.ReadOnlyDoubleWrapper;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import ste.lazyjava.safe.Safe;
import ste.llm.chat.model.Chat;
import ste.llm.chat.model.ChatTokenUsage;

/**
 * JavaFX view of the token usage of a {@link Chat}: read-only properties that
 * follow the chat's usage, always updated on the JavaFX Application Thread,
 * whatever thread reports the usage. Keeps the chat model free of JavaFX.
 *
 * <p>Create it on the JavaFX Application Thread; call {@link #dispose()} when
 * the chat is no longer shown.
 */
public class ChatUsage implements Safe {

    /** Value of {@link #contextFraction()} when the context limit is unknown. */
    public static final double UNKNOWN = -1.0;

    private final Chat chat;
    private final ContextWindows windows;
    private final Consumer<Chat> listener = c -> Platform.runLater(this::update);

    private final ReadOnlyIntegerWrapper inputTokens = new ReadOnlyIntegerWrapper(this, "inputTokens");
    private final ReadOnlyIntegerWrapper outputTokens = new ReadOnlyIntegerWrapper(this, "outputTokens");
    private final ReadOnlyIntegerWrapper totalTokens = new ReadOnlyIntegerWrapper(this, "totalTokens");
    private final ReadOnlyIntegerWrapper contextTokens = new ReadOnlyIntegerWrapper(this, "contextTokens");
    private final ReadOnlyObjectWrapper<Integer> contextLimit = new ReadOnlyObjectWrapper<>(this, "contextLimit");
    private final ReadOnlyDoubleWrapper contextFraction = new ReadOnlyDoubleWrapper(this, "contextFraction", UNKNOWN);
    private final ReadOnlyStringWrapper contextValue = new ReadOnlyStringWrapper(this, "contextValue");
    private final ReadOnlyStringWrapper inputValue = new ReadOnlyStringWrapper(this, "inputValue");
    private final ReadOnlyStringWrapper outputValue = new ReadOnlyStringWrapper(this, "outputValue");
    private final ReadOnlyStringWrapper contextText = new ReadOnlyStringWrapper(this, "contextText");
    private final ReadOnlyStringWrapper details = new ReadOnlyStringWrapper(this, "details");

    /**
     * @param chat the chat to follow
     * @param windows where context limits are looked up
     */
    public ChatUsage(final Chat chat, final ContextWindows windows) {
        requireNonNull(chat, "chat");
        requireNonNull(windows, "windows");
        this.chat = chat;
        this.windows = windows;
        chat.addTokenUsageListener(listener);
        update();
    }

    /** Stops following the chat. */
    public void dispose() {
        chat.removeTokenUsageListener(listener);
    }

    private void update() {
        final ChatTokenUsage usage = chat.tokenUsage();
        final int in = (usage == null) ? 0 : count(usage.inputTokenCount());
        final int out = (usage == null) ? 0 : count(usage.outputTokenCount());
        final int total = (usage == null) ? 0 : count(usage.totalTokenCount());
        final int context = (usage == null) ? 0 : count(usage.contextTokenCount());
        final Integer limit = windows.maxInputTokens(chat.modelName());

        inputTokens.set(in);
        outputTokens.set(out);
        totalTokens.set(total);
        contextTokens.set(context);
        contextLimit.set(limit);
        contextFraction.set((limit == null || limit <= 0) ? UNKNOWN : Math.min(1.0, (double) context / limit));

        contextText.set((contextFraction.get() == UNKNOWN)
            ? tokens(context)
            : compact(context) + " / " + tokens(limit) + " (" + Math.round(100.0 * context / limit) + "%)");
        contextValue.set(tokens(context));
        inputValue.set("In: " + tokens(in));
        outputValue.set("Out: " + tokens(out));
        details.set("Input tokens: " + in + "\nOutput tokens: " + out + "\nTotal tokens: " + total
            + "\nContext: " + context + ((limit == null) ? "" : " of " + limit)
            + "\nModel: " + ((chat.modelName() == null) ? "-" : chat.modelName()));
    }

    private int count(final Integer value) {
        return (value == null) ? 0 : value;
    }

    private String tokens(final int value) {
        return compact(value) + " tokens";
    }

    // 950 -> "950", 4100 -> "4.1K", 42000 -> "42K", 1047576 -> "1M"
    private String compact(final int value) {
        if (value < 1000) {
            return String.valueOf(value);
        }
        final boolean mega = value >= 1_000_000;
        final double scaled = value / (mega ? 1_000_000.0 : 1000.0);
        final String number = String.format(java.util.Locale.ROOT, "%.1f", scaled).replaceAll("\\.0$", "");
        return number + (mega ? "M" : "K");
    }

    /** @return cumulative input tokens */
    public int inputTokens() { return inputTokens.get(); }
    public ReadOnlyIntegerProperty inputTokensProperty() { return inputTokens.getReadOnlyProperty(); }

    /** @return cumulative output tokens */
    public int outputTokens() { return outputTokens.get(); }
    public ReadOnlyIntegerProperty outputTokensProperty() { return outputTokens.getReadOnlyProperty(); }

    /** @return cumulative total tokens */
    public int totalTokens() { return totalTokens.get(); }
    public ReadOnlyIntegerProperty totalTokensProperty() { return totalTokens.getReadOnlyProperty(); }

    /** @return input tokens of the last response, i.e. the context in use */
    public int contextTokens() { return contextTokens.get(); }
    public ReadOnlyIntegerProperty contextTokensProperty() { return contextTokens.getReadOnlyProperty(); }

    /** @return the context window of the chat's model, or null if unknown */
    public Integer contextLimit() { return contextLimit.get(); }
    public ReadOnlyObjectProperty<Integer> contextLimitProperty() { return contextLimit.getReadOnlyProperty(); }

    /** @return the used fraction of the context window in [0, 1], or {@link #UNKNOWN} */
    public double contextFraction() { return contextFraction.get(); }
    public ReadOnlyDoubleProperty contextFractionProperty() { return contextFraction.getReadOnlyProperty(); }

    /** @return the context in use, e.g. {@code 42K tokens} */
    public String contextValue() { return contextValue.get(); }
    public ReadOnlyStringProperty contextValueProperty() { return contextValue.getReadOnlyProperty(); }

    /** @return the cumulative input tokens, e.g. {@code In: 54.3K tokens} */
    public String inputValue() { return inputValue.get(); }
    public ReadOnlyStringProperty inputValueProperty() { return inputValue.getReadOnlyProperty(); }

    /** @return the cumulative output tokens, e.g. {@code Out: 4.1K tokens} */
    public String outputValue() { return outputValue.get(); }
    public ReadOnlyStringProperty outputValueProperty() { return outputValue.getReadOnlyProperty(); }

    /** @return the context against its limit, e.g. {@code 42K / 128K tokens (33%)}, or {@code 42K tokens} if the limit is unknown */
    public String contextText() { return contextText.get(); }
    public ReadOnlyStringProperty contextTextProperty() { return contextText.getReadOnlyProperty(); }

    /** @return the full counts, for tooltips */
    public String details() { return details.get(); }
    public ReadOnlyStringProperty detailsProperty() { return details.getReadOnlyProperty(); }
}
