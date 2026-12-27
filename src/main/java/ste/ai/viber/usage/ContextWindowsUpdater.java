package ste.ai.viber.usage;

import java.io.IOException;
import java.io.PrintStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Duration;
import java.util.Arrays;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.json.JSONObject;

/**
 * Downloads the public LiteLLM model registry and writes a reduced copy with
 * only the chat models with a known {@code max_input_tokens} of the given
 * providers, plus the models of the given families from any provider (a family
 * matches when the model name, without provider prefix, starts with it, e.g.
 * {@code gpt-oss} matches {@code groq/openai/gpt-oss-120b}). Each entry keeps
 * {@code max_input_tokens}, {@code max_output_tokens} (when known) and
 * {@code litellm_provider}, so the result is still a LiteLLM-formatted file
 * readable by {@link ContextWindows}.
 *
 * <p>Launched by {@code bin/update-context-windows}:
 * <pre>
 * update-context-windows [--url URL] [--output FILE] [--providers p1,p2,...] [--families f1,f2,...]
 * </pre>
 * The output is written to a temporary file and moved into place, so a failed
 * update never leaves a broken file behind.
 */
public class ContextWindowsUpdater {

    /** Where the LiteLLM registry is downloaded from by default. */
    public static final URI DEFAULT_URL = URI.create(
        "https://raw.githubusercontent.com/BerriAI/litellm/main/model_prices_and_context_window.json");

    /** Where the reduced list is written by default: where Viber looks for it. */
    public static final Path DEFAULT_OUTPUT = ContextWindows.USER_FILE;

    /** The providers kept by default: the most used ones. */
    public static final Set<String> DEFAULT_PROVIDERS = Set.of(
        "openai", "anthropic", "gemini", "mistral", "deepseek", "xai",
        "groq", "ollama", "openrouter", "perplexity", "together_ai");

    /** The model families kept from any provider by default: OpenAI open-weight models. */
    public static final Set<String> DEFAULT_FAMILIES = Set.of("gpt-oss");

    private static final String MAX_INPUT_TOKENS = "max_input_tokens";
    private static final String MAX_OUTPUT_TOKENS = "max_output_tokens";
    private static final String PROVIDER = "litellm_provider";
    private static final String USAGE =
        "usage: update-context-windows [--url URL] [--output FILE] [--providers p1,p2,...] [--families f1,f2,...]";

    /** Builds the HTTP client used to download the registry; replaced in tests. */
    HttpClient.Builder http = HttpClient.newBuilder();

    /**
     * Command line entry point.
     *
     * @param args the command line arguments
     */
    public static void main(final String[] args) {
        System.exit(new ContextWindowsUpdater().run(args, System.out, System.err));
    }

    /**
     * Parses the arguments, runs the update and reports the outcome.
     *
     * @param args the command line arguments
     * @param out where the outcome is reported
     * @param err where errors are reported
     * @return 0 on success, 1 on failure, 2 on wrong arguments
     */
    public int run(final String[] args, final PrintStream out, final PrintStream err) {
        URI url = DEFAULT_URL;
        Path output = DEFAULT_OUTPUT;
        Set<String> providers = DEFAULT_PROVIDERS;
        Set<String> families = DEFAULT_FAMILIES;
        try {
            for (int i = 0; i < args.length; i++) {
                switch (args[i]) {
                    case "--url" -> url = URI.create(args[++i]);
                    case "--output" -> output = Path.of(args[++i]);
                    case "--providers" -> providers = list(args[++i]);
                    case "--families" -> families = list(args[++i]);
                    case "-h", "--help" -> {
                        out.println(USAGE);
                        return 0;
                    }
                    default -> throw new IllegalArgumentException("unknown option " + args[i]);
                }
            }
        } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException x) {
            err.println("error: " + ((x instanceof ArrayIndexOutOfBoundsException) ? "missing option value" : x.getMessage()));
            err.println(USAGE);
            return 2;
        }

        try {
            final int kept = update(url, output, providers, families);
            out.println("kept " + kept + " models from providers " + new TreeSet<>(providers)
                + " and families " + new TreeSet<>(families) + "; written " + output.toAbsolutePath());
            out.println("restart Viber to use the new list");
            return 0;
        } catch (Exception x) {
            err.println("error: update failed, " + output + " unchanged: " + x.getMessage());
            return 1;
        }
    }

    /**
     * Downloads the registry, reduces it and writes it.
     *
     * @param url where to download the LiteLLM registry from
     * @param output the file to write
     * @param providers the providers to keep
     * @param families the model families to keep from any provider
     * @return the number of models written
     * @throws IOException if the download, the parsing or the writing fail
     * @throws InterruptedException if interrupted while downloading
     */
    public int update(final URI url, final Path output, final Set<String> providers, final Set<String> families)
    throws IOException, InterruptedException {
        final JSONObject reduced = reduce(new JSONObject(download(url)), providers, families);
        write(reduced, output);
        return reduced.length();
    }

    /**
     * @param registry the LiteLLM registry
     * @param providers the providers to keep
     * @param families the model families to keep from any provider
     * @return the chat models of the providers and families with a numeric {@code max_input_tokens},
     *         with only {@code max_input_tokens}, {@code max_output_tokens} and {@code litellm_provider}
     */
    public JSONObject reduce(final JSONObject registry, final Set<String> providers, final Set<String> families) {
        final JSONObject reduced = new JSONObject();
        for (final String name : new TreeSet<>(registry.keySet())) {
            final JSONObject entry = registry.optJSONObject(name);
            if (entry != null
                && "chat".equals(entry.opt("mode"))
                && (providers.contains(entry.optString(PROVIDER)) || inFamily(name, families))
                && entry.opt(MAX_INPUT_TOKENS) instanceof Number input) {
                final JSONObject kept = new JSONObject()
                    .put(MAX_INPUT_TOKENS, input.intValue())
                    .put(PROVIDER, entry.optString(PROVIDER));
                if (entry.opt(MAX_OUTPUT_TOKENS) instanceof Number output) {
                    kept.put(MAX_OUTPUT_TOKENS, output.intValue());
                }
                reduced.put(name, kept);
            }
        }
        return reduced;
    }

    private boolean inFamily(final String name, final Set<String> families) {
        final String bare = name.substring(name.lastIndexOf('/') + 1);
        return families.stream().anyMatch(bare::startsWith);
    }

    private Set<String> list(final String value) {
        return Arrays.stream(value.split(",")).map(String::trim).filter(v -> !v.isEmpty()).collect(Collectors.toSet());
    }

    private String download(final URI url) throws IOException, InterruptedException {
        final HttpClient client = http
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(30))
            .build();
        final HttpResponse<String> response = client.send(
            HttpRequest.newBuilder(url).timeout(Duration.ofMinutes(2)).GET().build(),
            HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() != 200) {
            throw new IOException("download of " + url + " failed with HTTP status " + response.statusCode());
        }
        return response.body();
    }

    // one model per line, sorted by name: refreshes are easy to diff
    private String sorted(final JSONObject reduced) {
        return new TreeSet<>(reduced.keySet()).stream()
            .map(name -> JSONObject.quote(name) + ":" + reduced.getJSONObject(name).toString())
            .collect(Collectors.joining(",\n", "{\n", "\n}\n"));
    }

    private void write(final JSONObject reduced, final Path output) throws IOException {
        final Path target = output.toAbsolutePath();
        Files.createDirectories(target.getParent());
        final Path temp = Files.createTempFile(target.getParent(), target.getFileName().toString(), ".tmp");
        try {
            Files.writeString(temp, sorted(reduced), StandardCharsets.UTF_8);
            if (Files.getFileStore(temp).supportsFileAttributeView("posix")) {
                Files.setPosixFilePermissions(temp, PosixFilePermissions.fromString("rw-r--r--"));
            }
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
