package ste.ai.viber.cli.command;

import java.net.URI;
import java.nio.file.Path;
import java.util.List;

import picocli.CommandLine;


public class CLIOptions {

    /** The model used when {@code --model} is not given. */
    public static final String DEFAULT_MODEL = "gpt-4o-mini";

    @CommandLine.Option(
        names = {"--key"},
        description = "API key for the LLM provider"
    )
    String key;

    @CommandLine.Option(
        names = {"--gui"},
        description = "Start the standalone GUI application"
    )
    boolean gui;

    public boolean isGui() {
        return gui;
    }

    @CommandLine.Option(
        names = {"--endpoint"},
        description = "Base URL of the LLM provider (default: OpenAI)",
        defaultValue = "https://api.openai.com/v1"
    )
    String endpoint;

    @CommandLine.Option(
        names = {"--model"},
        description = "Model name to use (default: " + DEFAULT_MODEL + ")",
        defaultValue = DEFAULT_MODEL
    )
    String model = DEFAULT_MODEL;

    @CommandLine.Option(
        names = {"--system-prompt"},
        description = "System prompt for the actor"
    )
    String systemPrompt = "You are a helpful assistant.";

    @CommandLine.Option(
        names = {"--show-log"},
        description = "Show a JavaFX window with HTTP request/response logs during the chat session"
    )
    boolean showLog;

    public boolean isShowLog() {
        return showLog;
    }

    @CommandLine.Option(
        names = {"--echo"},
        description = "Echo mode: actor repeats user input without calling an LLM"
    )
    boolean echo;

    public boolean isEcho() {
        return echo;
    }

    @CommandLine.Option(
        names = {"--mcp"},
        paramLabel = "<url>",
        description = "Full http(s) URL of the UzzoMCP server to connect to, instead of discovering one (e.g. http://localhost:8990/mcp)",
        converter = McpUrlConverter.class
    )
    URI mcp;

    /**
     * @return the MCP server URL given with --mcp, or null when servers are discovered
     */
    public URI mcp() {
        return mcp;
    }

    /**
     * @param mcp the MCP server URL to connect to, or null to discover servers
     */
    public void mcp(URI mcp) {
        this.mcp = mcp;
    }

    @CommandLine.Option(
        names = {"--project"},
        paramLabel = "<dir>",
        description = "Project directory Viber works on (default: the current directory)",
        converter = ProjectDirectoryConverter.class
    )
    Path project;

    /**
     * @return the project base directory: the --project value, or the JVM
     *         working directory (user.dir) when the option is not given;
     *         always absolute and normalized
     */
    public Path project() {
        return (project != null ? project : Path.of(System.getProperty("user.dir")))
            .toAbsolutePath().normalize();
    }

    /**
     * @param project the project base directory, or null for the working directory
     */
    public void project(final Path project) {
        this.project = project;
    }

    private List<String> arguments = List.of();

    /**
     * @return the command line arguments Viber was started with
     */
    public List<String> arguments() {
        return arguments;
    }

    /**
     * @param arguments the command line arguments Viber was started with
     */
    public void arguments(final String... arguments) {
        this.arguments = List.of(arguments);
    }

    public String key() {
        return key;
    }

    public void key(String key) {
        this.key = key;
    }

    public String endpoint() {
        return endpoint;
    }

    public String model() {
        return model;
    }

    /**
     * Sets the name of the model to use.
     *
     * @param model the model name, as given with {@code --model}
     */
    public void model(String model) {
        this.model = model;
    }

    public String systemPrompt() {
        return systemPrompt;
    }
}
