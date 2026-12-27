package ste.ai.viber.usage;

import static org.assertj.core.api.BDDAssertions.then;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

class ContextWindowsTest {

    private static final String TEST = "/ste/ai/viber/usage/test_models.json";

    @Test
    void known_model_resolves_its_limit() {
        then(new ContextWindows(TEST).maxInputTokens("gpt-4o")).isEqualTo(128000);
    }

    @Test
    void provider_prefixed_name_falls_back_to_the_bare_name() {
        then(new ContextWindows(TEST).maxInputTokens("openai/gpt-4o")).isEqualTo(128000);
    }

    @Test
    void bare_name_matches_a_provider_prefixed_entry() {
        then(new ContextWindows(TEST).maxInputTokens("gpt-4.1")).isEqualTo(1047576);
    }

    @Test
    void known_model_resolves_its_output_limit() {
        final ContextWindows windows = new ContextWindows(TEST);
        then(windows.maxOutputTokens("gpt-4o")).isEqualTo(16384);
        then(windows.maxOutputTokens("openai/gpt-4o")).isEqualTo(16384);
        then(windows.maxOutputTokens("openai/gpt-4.1")).isNull();
        then(windows.maxOutputTokens("my-local-model")).isNull();
    }

    @Test
    void unknown_model_has_no_limit() {
        final ContextWindows windows = new ContextWindows(TEST);
        then(windows.maxInputTokens("my-local-model")).isNull();
        then(windows.maxInputTokens(null)).isNull();
        then(windows.maxInputTokens("sample_spec")).isNull();
    }

    @Test
    void entry_without_max_input_tokens_has_no_limit() {
        then(new ContextWindows(TEST).maxInputTokens("some-model")).isNull();
    }

    @Test
    void unreadable_resource_has_no_limits_and_warns_once() {
        final List<LogRecord> records = new ArrayList<>();
        final Handler handler = new Handler() {
            @Override public void publish(LogRecord r) { if (r.getLevel() == Level.WARNING) records.add(r); }
            @Override public void flush() { }
            @Override public void close() { }
        };
        final Logger log = Logger.getLogger(ContextWindows.class.getName());
        log.addHandler(handler);
        try {
            final ContextWindows missing = new ContextWindows("/does/not/exist.json");
            then(missing.maxInputTokens("gpt-4o")).isNull();
            then(missing.maxInputTokens("gpt-4o")).isNull();
            then(records).hasSize(1);

            then(new ContextWindows("/ste/ai/viber/usage/malformed.json").maxInputTokens("gpt-4o")).isNull();
            then(records).hasSize(2);
        } finally {
            log.removeHandler(handler);
        }
    }

    @Test
    void bundled_snapshot_knows_gpt_4o() {
        final ContextWindows bundled = new ContextWindows();
        then(bundled.maxInputTokens("gpt-4o")).isEqualTo(128000);
        then(bundled.maxInputTokens("gemini-2.5-pro")).isPositive();
    }

    @Test
    void refreshed_file_is_used_in_place_of_the_bundled_snapshot(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        final java.nio.file.Path file = dir.resolve("models.json");
        java.nio.file.Files.writeString(file, "{\"brand-new-model\":{\"max_input_tokens\":64000}}");

        final ContextWindows windows = new ContextWindows(file, TEST);

        then(windows.maxInputTokens("brand-new-model")).isEqualTo(64000);
        then(windows.maxInputTokens("gpt-4o")).isNull();
    }

    @Test
    void missing_or_broken_refreshed_file_falls_back_to_the_bundled_snapshot(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        then(new ContextWindows(dir.resolve("none.json"), TEST).maxInputTokens("gpt-4o")).isEqualTo(128000);

        final java.nio.file.Path broken = dir.resolve("broken.json");
        java.nio.file.Files.writeString(broken, "{ not json");
        then(new ContextWindows(broken, TEST).maxInputTokens("gpt-4o")).isEqualTo(128000);
    }
}
