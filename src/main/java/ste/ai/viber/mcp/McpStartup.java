package ste.ai.viber.mcp;

import java.net.URI;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.ForkJoinPool;
import java.util.function.Function;
import java.util.function.Supplier;

import ste.uzzo.mcp.client.DiscoveredServer;
import ste.uzzo.mcp.client.RegistrationResult;
import ste.uzzo.mcp.client.ServerDiscovery;
import ste.uzzo.mcp.client.ServerToolProvider;

/**
 * Runs MCP discovery and connection work away from the JavaFX application thread.
 */
public final class McpStartup {

    private final Executor executor;
    private final Supplier<List<DiscoveredServer>> discovery;
    private final Function<DiscoveredServer, McpSession> connector;
    private final Supplier<Path> workingDirectory;
    private final Function<URI, McpSession> urlConnector;

    /**
     * Creates a startup handler using the default client library, registering
     * on the given project base directory.
     *
     * @param baseDirectory the project base directory
     */
    public McpStartup(final Path baseDirectory) {
        this(ForkJoinPool.commonPool(), ServerDiscovery::discover,
            server -> new ServerMcpSession(ServerToolProvider.of(server)),
            () -> Objects.requireNonNull(baseDirectory, "baseDirectory"));
    }

    /**
     * Creates a handler with injectable discovery and connection operations.
     *
     * @param executor background executor
     * @param discovery server discovery operation
     * @param connector server connection operation
     */
    public McpStartup(
        Executor executor,
        Supplier<List<DiscoveredServer>> discovery,
        Function<DiscoveredServer, McpSession> connector
    ) {
        this(executor, discovery, connector, () -> Path.of(System.getProperty("user.dir")));
    }

    /**
     * Creates a handler with injectable discovery, connection, and working-directory operations.
     *
     * @param executor background executor
     * @param discovery server discovery operation
     * @param connector server connection operation
     * @param workingDirectory JVM working-directory operation
     */
    public McpStartup(
        Executor executor,
        Supplier<List<DiscoveredServer>> discovery,
        Function<DiscoveredServer, McpSession> connector,
        Supplier<Path> workingDirectory
    ) {
        this(executor, discovery, connector, workingDirectory,
            url -> new ServerMcpSession(ServerToolProvider.of(url.toString())));
    }

    /**
     * Creates a handler with injectable discovery, connection, working-directory and URL connection operations.
     *
     * @param executor background executor
     * @param discovery server discovery operation
     * @param connector discovered-server connection operation
     * @param workingDirectory JVM working-directory operation
     * @param urlConnector connection operation for a server given by URL
     */
    public McpStartup(
        Executor executor,
        Supplier<List<DiscoveredServer>> discovery,
        Function<DiscoveredServer, McpSession> connector,
        Supplier<Path> workingDirectory,
        Function<URI, McpSession> urlConnector
    ) {
        this.executor = Objects.requireNonNull(executor, "executor");
        this.discovery = Objects.requireNonNull(discovery, "discovery");
        this.connector = Objects.requireNonNull(connector, "connector");
        this.workingDirectory = Objects.requireNonNull(workingDirectory, "workingDirectory");
        this.urlConnector = Objects.requireNonNull(urlConnector, "urlConnector");
    }

    /**
     * @return the absolute, normalized directory Viber registers on
     */
    public Path baseDirectory() {
        return workingDirectory.get().toAbsolutePath().normalize();
    }

    /**
     * Discovers MCP servers using the client library's default timeout.
     *
     * @return the discovered servers
     */
    public CompletableFuture<List<DiscoveredServer>> discover() {
        return CompletableFuture.supplyAsync(discovery, executor);
    }

    /**
     * Connects to the specified server.
     *
     * @param server selected server
     * @return the established session
     */
    public CompletableFuture<Connection> connect(DiscoveredServer server) {
        return connect(() -> connector.apply(server));
    }

    /**
     * Connects to the server at the given URL, without discovery.
     *
     * @param url full http or https URL of the server
     * @return the established session
     */
    public CompletableFuture<Connection> connect(URI url) {
        return connect(() -> urlConnector.apply(url));
    }

    private CompletableFuture<Connection> connect(Supplier<McpSession> sessionFactory) {
        return CompletableFuture.supplyAsync(() -> {
            McpSession session = sessionFactory.get();
            try {
                Path basedir = baseDirectory();
                boolean granted = session.registerAgent(
                    "Viber",
                    UUID.randomUUID().toString(),
                    basedir,
                    List.of(
                        "fs:rw:" + basedir,
                        "https:r:/",
                        "userinfo:r:/"
                    )
                );
                return new Connection(
                    session,
                    granted ? RegistrationStatus.GRANTED : RegistrationStatus.DENIED,
                    null
                );
            } catch (Exception e) {
                return new Connection(session, RegistrationStatus.FAILED, e);
            }
        }, executor);
    }

    /**
     * The active MCP session and the outcome of registering Viber with it.
     *
     * @param session connected MCP session
     * @param registrationStatus requested grant outcome
     * @param registrationFailure registration exception, if any
     */
    public record Connection(McpSession session, RegistrationStatus registrationStatus, Exception registrationFailure) {
    }

    /**
     * Registration outcome for Viber's requested filesystem grant.
     */
    public enum RegistrationStatus {
        GRANTED,
        DENIED,
        FAILED
    }

    private record ServerMcpSession(ServerToolProvider provider) implements McpSession {
        @Override
        public ServerToolProvider toolProvider() {
            return provider;
        }

        @Override
        public boolean registerAgent(String name, String id, Path basedir, List<String> grants) {
            RegistrationResult registration = provider.registerAgent(name, id, basedir, grants);
            return grants.stream().allMatch(requested ->
                registration.grants().stream()
                    .anyMatch(outcome -> outcome.grant().equals(requested) && outcome.accepted()));
        }

        @Override
        public void close() throws Exception {
            provider.close();
        }
    }
}
