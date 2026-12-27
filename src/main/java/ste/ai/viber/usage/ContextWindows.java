package ste.ai.viber.usage;

import dev.dirs.ProjectDirectories;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.json.JSONObject;

/**
 * Knows the context window (maximum input tokens) and the maximum output tokens
 * of LLM models, read from {@code models.json}: a reduced snapshot of the public
 * LiteLLM registry {@code model_prices_and_context_window.json}, bundled as a
 * classpath resource.
 *
 * <p>A model is matched on its exact name first, then on the name without the
 * provider prefix ({@code openai/gpt-4o} matches {@code gpt-4o}); entries named
 * with a provider prefix are also found by their bare name.
 *
 * <p>If a refreshed list exists in the Viber data directory ({@link #USER_FILE},
 * written by {@code bin/update-context-windows}), it is used in place of the
 * bundled snapshot; if it is unreadable the bundled snapshot is used. The list
 * is read lazily, once; if no list can be read no model has a known limit and
 * a warning is logged.
 */
public class ContextWindows {

    /** Classpath location of the bundled LiteLLM snapshot. */
    public static final String DEFAULT_RESOURCE = "/ste/ai/viber/usage/models.json";

    /** The refreshed list in the Viber data directory, used when present. */
    public static final Path USER_FILE =
        Path.of(ProjectDirectories.from("viber", "", "viber").dataDir).resolve("models.json");

    private static final Logger LOG = Logger.getLogger(ContextWindows.class.getName());
    private static final String MAX_INPUT_TOKENS = "max_input_tokens";
    private static final String MAX_OUTPUT_TOKENS = "max_output_tokens";

    /** The limits of a model; the output limit may be null. */
    private record Limits(int input, Integer output) {
    }

    private final Path file;
    private final String resource;
    private Map<String, Limits> limits;

    /** Uses the refreshed list in the data directory if present, otherwise the bundled snapshot. */
    public ContextWindows() {
        this(USER_FILE, DEFAULT_RESOURCE);
    }

    /**
     * @param resource the classpath location of a LiteLLM-formatted JSON file
     */
    public ContextWindows(final String resource) {
        this(null, resource);
    }

    /**
     * @param file a LiteLLM-formatted JSON file used if it exists and is readable, may be null
     * @param resource the classpath location of the LiteLLM-formatted JSON file used otherwise
     */
    public ContextWindows(final Path file, final String resource) {
        this.file = file;
        this.resource = resource;
    }

    /**
     * @param modelName the model name, as reported by the provider; may be null
     * @return the maximum input tokens of the model, or null if unknown
     */
    public Integer maxInputTokens(final String modelName) {
        final Limits found = find(modelName);
        return (found == null) ? null : found.input();
    }

    /**
     * @param modelName the model name, as reported by the provider; may be null
     * @return the maximum output tokens of the model, or null if unknown
     */
    public Integer maxOutputTokens(final String modelName) {
        final Limits found = find(modelName);
        return (found == null) ? null : found.output();
    }

    private Limits find(final String modelName) {
        if (modelName == null) {
            return null;
        }
        final Map<String, Limits> known = limits();
        final Limits found = known.get(modelName);
        return (found != null) ? found : known.get(bareName(modelName));
    }

    private synchronized Map<String, Limits> limits() {
        if (limits == null) {
            limits = load();
        }
        return limits;
    }

    private Map<String, Limits> load() {
        if (file != null && Files.isRegularFile(file)) {
            try {
                return parse(Files.readString(file, StandardCharsets.UTF_8));
            } catch (Exception x) {
                LOG.log(Level.WARNING, "context window list {0} unreadable, using the bundled one: {1}",
                    new Object[]{file, x.getMessage()});
            }
        }
        try (InputStream in = ContextWindows.class.getResourceAsStream(resource)) {
            if (in == null) {
                LOG.log(Level.WARNING, "context window registry {0} not found", resource);
                return new HashMap<>();
            }
            return parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (Exception x) {
            LOG.log(Level.WARNING, "context window registry {0} unreadable: {1}", new Object[]{resource, x.getMessage()});
            return new HashMap<>();
        }
    }

    private Map<String, Limits> parse(final String json) {
        final Map<String, Limits> result = new HashMap<>();
        final JSONObject registry = new JSONObject(json);
        for (final String name : registry.keySet()) {
            final JSONObject entry = registry.optJSONObject(name);
            if (entry != null && entry.opt(MAX_INPUT_TOKENS) instanceof Number input) {
                final Integer output = (entry.opt(MAX_OUTPUT_TOKENS) instanceof Number n) ? n.intValue() : null;
                result.put(name, new Limits(input.intValue(), output));
            }
        }
        // bare names of provider-prefixed entries, without overriding exact entries
        new HashMap<>(result).forEach((name, limit) -> result.putIfAbsent(bareName(name), limit));
        return result;
    }

    private String bareName(final String name) {
        return name.substring(name.lastIndexOf('/') + 1);
    }
}
