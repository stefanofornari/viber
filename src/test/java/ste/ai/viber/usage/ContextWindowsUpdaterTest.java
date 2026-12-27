package ste.ai.viber.usage;

import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenThrownBy;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import org.json.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ste.xtest.net.http.HttpClientStubber;
import ste.xtest.net.http.StubHttpClient.NetworkError;
import ste.xtest.net.http.StubHttpClient.StubHttpResponse;

class ContextWindowsUpdaterTest {

    private static final String URL = "https://litellm.example.com/registry.json";

    private static final String REGISTRY = """
        {
          "sample_spec": { "max_input_tokens": "max input tokens", "mode": "chat", "litellm_provider": "openai" },
          "gpt-4o": { "max_input_tokens": 128000, "max_output_tokens": 16384, "mode": "chat", "litellm_provider": "openai", "input_cost_per_token": 0.1 },
          "text-embedding-3-small": { "max_input_tokens": 8191, "mode": "embedding", "litellm_provider": "openai" },
          "acme-1": { "max_input_tokens": 8000, "mode": "chat", "litellm_provider": "acme" },
          "gpt-x": { "mode": "chat", "litellm_provider": "openai" },
          "fireworks_ai/accounts/fireworks/models/gpt-oss-120b": { "max_input_tokens": 131072, "max_output_tokens": 131072, "mode": "chat", "litellm_provider": "fireworks_ai" },
          "fireworks_ai/llama-4": { "max_input_tokens": 100000, "mode": "chat", "litellm_provider": "fireworks_ai" }
        }
        """;

    @TempDir
    Path dir;

    private ContextWindowsUpdater updater;

    @BeforeEach
    void setUp() {
        updater = new ContextWindowsUpdater();
        stub(new StubHttpResponse<String>().json(REGISTRY));
    }

    private void stub(final Object response) {
        updater.http = new HttpClientStubber().withStub(URL, (StubHttpResponse) response);
    }

    @Test
    void keeps_chat_models_of_the_providers_and_families_with_their_limits() throws Exception {
        final Path out = dir.resolve("cw.json");

        then(updater.update(URI.create(URL), out, ContextWindowsUpdater.DEFAULT_PROVIDERS,
            ContextWindowsUpdater.DEFAULT_FAMILIES)).isEqualTo(2);

        final JSONObject result = new JSONObject(Files.readString(out));
        then(result.keySet()).containsExactlyInAnyOrder("gpt-4o", "fireworks_ai/accounts/fireworks/models/gpt-oss-120b");
        then(result.getJSONObject("gpt-4o").toMap())
            .containsOnlyKeys("max_input_tokens", "max_output_tokens", "litellm_provider")
            .containsEntry("max_input_tokens", 128000)
            .containsEntry("max_output_tokens", 16384)
            .containsEntry("litellm_provider", "openai");
    }

    @Test
    void output_has_one_model_per_line_sorted_by_name_and_is_world_readable() throws Exception {
        final Path out = dir.resolve("cw.json");

        updater.update(URI.create(URL), out, Set.of("openai", "acme"), Set.of());

        then(Files.readAllLines(out)).hasSize(4);
        then(Files.readAllLines(out).get(1)).startsWith("\"acme-1\":");
        then(Files.readAllLines(out).get(2)).startsWith("\"gpt-4o\":");
        then(java.nio.file.attribute.PosixFilePermissions.toString(Files.getPosixFilePermissions(out))).isEqualTo("rw-r--r--");
    }

    @Test
    void entries_without_output_limit_keep_only_the_input_limit() throws Exception {
        final Path out = dir.resolve("cw.json");

        updater.update(URI.create(URL), out, Set.of("acme"), Set.of());

        final JSONObject result = new JSONObject(Files.readString(out));
        then(result.keySet()).containsExactly("acme-1");
        then(result.getJSONObject("acme-1").toMap()).containsOnlyKeys("max_input_tokens", "litellm_provider");
    }

    @Test
    void output_is_readable_by_context_windows() throws Exception {
        final Path out = dir.resolve("cw.json");
        updater.update(URI.create(URL), out, ContextWindowsUpdater.DEFAULT_PROVIDERS, ContextWindowsUpdater.DEFAULT_FAMILIES);

        final ContextWindows windows = new ContextWindows(out, "/does/not/exist.json");
        then(windows.maxInputTokens("gpt-4o")).isEqualTo(128000);
        then(windows.maxOutputTokens("gpt-4o")).isEqualTo(16384);
        then(windows.maxInputTokens("gpt-oss-120b")).isEqualTo(131072);
    }

    @Test
    void failed_download_keeps_the_previous_file() throws Exception {
        final Path out = dir.resolve("cw.json");
        Files.writeString(out, "{\"old\":{\"max_input_tokens\":1}}");

        stub(new StubHttpResponse<String>().statusCode(404).text("missing"));
        thenThrownBy(() -> updater.update(URI.create(URL), out, Set.of("openai"), Set.of())).hasMessageContaining("404");

        stub(new StubHttpResponse<String>().json("{ not json"));
        thenThrownBy(() -> updater.update(URI.create(URL), out, Set.of("openai"), Set.of()));

        updater.http = new HttpClientStubber().withStub(URL, new NetworkError());
        thenThrownBy(() -> updater.update(URI.create(URL), out, Set.of("openai"), Set.of())).hasMessageContaining("network error");

        then(Files.readString(out)).isEqualTo("{\"old\":{\"max_input_tokens\":1}}");
        try (var files = Files.list(dir)) {
            then(files).containsExactly(out);
        }
    }

    @Test
    void run_reports_kept_models_and_output_and_returns_zero() throws Exception {
        final Path out = dir.resolve("sub/cw.json");
        final ByteArrayOutputStream stdout = new ByteArrayOutputStream();

        final int status = updater.run(new String[] {
            "--url", URL, "--output", out.toString(), "--providers", "openai,acme", "--families", ""
        }, new PrintStream(stdout, true, StandardCharsets.UTF_8), System.err);

        then(status).isZero();
        then(stdout.toString(StandardCharsets.UTF_8)).contains("2 models", out.toString());
        then(new JSONObject(Files.readString(out)).keySet()).containsExactlyInAnyOrder("gpt-4o", "acme-1");
    }

    @Test
    void run_reports_errors_and_returns_non_zero() {
        final ByteArrayOutputStream stderr = new ByteArrayOutputStream();
        stub(new StubHttpResponse<String>().statusCode(500).text("boom"));

        final int status = updater.run(new String[] {"--url", URL, "--output", dir.resolve("cw.json").toString()},
            System.out, new PrintStream(stderr, true, StandardCharsets.UTF_8));

        then(status).isEqualTo(1);
        then(stderr.toString(StandardCharsets.UTF_8)).contains("500");
        then(dir.resolve("cw.json")).doesNotExist();
    }

    @Test
    void run_rejects_unknown_options() {
        final ByteArrayOutputStream stderr = new ByteArrayOutputStream();

        then(updater.run(new String[] {"--bogus"}, System.out, new PrintStream(stderr, true, StandardCharsets.UTF_8))).isEqualTo(2);
        then(stderr.toString(StandardCharsets.UTF_8)).contains("--bogus", "usage:");
    }

    @Test
    void default_output_is_in_the_viber_data_directory() {
        then(ContextWindowsUpdater.DEFAULT_OUTPUT.getFileName().toString()).isEqualTo("models.json");
        then(ContextWindowsUpdater.DEFAULT_OUTPUT.getParent().toString()).containsIgnoringCase("viber");
    }
}
