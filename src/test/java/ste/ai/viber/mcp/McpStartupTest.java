package ste.ai.viber.mcp;

import static org.assertj.core.api.BDDAssertions.then;

import java.net.URI;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import dev.langchain4j.service.tool.ToolProvider;
import dev.langchain4j.service.tool.ToolProviderResult;

import org.junit.jupiter.api.Test;

import ste.uzzo.mcp.client.DiscoveredServer;

class McpStartupTest {

    @Test
    void discovers_servers_on_a_background_executor() throws Exception {
        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            Thread caller = Thread.currentThread();
            AtomicReference<Thread> discoveryThread = new AtomicReference<>();
            DiscoveredServer server = new DiscoveredServer("Uzzo", "127.0.0.1", 8990, "/mcp", "");
            McpStartup startup = new McpStartup(executor, () -> {
                discoveryThread.set(Thread.currentThread());
                return List.of(server);
            }, ignored -> new TestMcpSession());

            List<DiscoveredServer> result = startup.discover().get(2, TimeUnit.SECONDS);

            then(result).containsExactly(server);
            then(discoveryThread.get()).isNotSameAs(caller);
        }
    }

    @Test
    void connects_to_only_the_selected_server_on_a_background_executor() throws Exception {
        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            DiscoveredServer server = new DiscoveredServer("Uzzo", "127.0.0.1", 8990, "/mcp", "");
            TestMcpSession session = new TestMcpSession();
            AtomicReference<DiscoveredServer> connectedServer = new AtomicReference<>();
            AtomicReference<Thread> connectionThread = new AtomicReference<>();
            McpStartup startup = new McpStartup(executor, List::of, selected -> {
                connectedServer.set(selected);
                connectionThread.set(Thread.currentThread());
                return session;
            }, () -> Path.of("/work/acme"));

            McpStartup.Connection result = startup.connect(server).get(2, TimeUnit.SECONDS);

            then(result.session()).isSameAs(session);
            then(connectedServer.get()).isSameAs(server);
            then(connectionThread.get()).isNotSameAs(Thread.currentThread());
            then(session.registrationThread).isNotSameAs(Thread.currentThread());
        }
    }

    @Test
    void registers_viber_with_filesystem_https_and_userinfo_grants() throws Exception {
        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            TestMcpSession session = new TestMcpSession();
            McpStartup startup = new McpStartup(executor, List::of, ignored -> session, () -> Path.of("/work/acme"));
            DiscoveredServer server = new DiscoveredServer("Uzzo", "127.0.0.1", 8990, "/mcp", "");

            McpStartup.Connection connection = startup.connect(server).get(2, TimeUnit.SECONDS);

            then(session.agentName).isEqualTo("Viber");
            then(session.agentId).matches("[0-9a-fA-F-]{36}");
            then(session.baseDirectory).isEqualTo(Path.of("/work/acme"));
            then(session.grants).containsExactly(
                "fs:rw:/work/acme",
                "https:r:/",
                "userinfo:r:/");
            then(connection.registrationStatus()).isEqualTo(McpStartup.RegistrationStatus.GRANTED);
        }
    }

    @Test
    void a_denied_grant_keeps_the_mcp_session_connected() throws Exception {
        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            TestMcpSession session = new TestMcpSession();
            session.grantAccepted = false;
            McpStartup startup = new McpStartup(executor, List::of, ignored -> session, () -> Path.of("/work/acme"));
            DiscoveredServer server = new DiscoveredServer("Uzzo", "127.0.0.1", 8990, "/mcp", "");

            McpStartup.Connection connection = startup.connect(server).get(2, TimeUnit.SECONDS);

            then(connection.session()).isSameAs(session);
            then(connection.registrationStatus()).isEqualTo(McpStartup.RegistrationStatus.DENIED);
            then(connection.registrationFailure()).isNull();
        }
    }

    @Test
    void a_registration_failure_keeps_the_mcp_session_and_reports_the_error() throws Exception {
        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            TestMcpSession session = new TestMcpSession();
            IllegalStateException failure = new IllegalStateException("registration rejected");
            session.registrationFailure = failure;
            McpStartup startup = new McpStartup(executor, List::of, ignored -> session, () -> Path.of("/work/acme"));
            DiscoveredServer server = new DiscoveredServer("Uzzo", "127.0.0.1", 8990, "/mcp", "");

            McpStartup.Connection connection = startup.connect(server).get(2, TimeUnit.SECONDS);

            then(connection.session()).isSameAs(session);
            then(connection.registrationStatus()).isEqualTo(McpStartup.RegistrationStatus.FAILED);
            then(connection.registrationFailure()).isSameAs(failure);
        }
    }

    @Test
    void discovery_returns_no_servers_without_attempting_a_connection() throws Exception {
        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            AtomicReference<DiscoveredServer> connectedServer = new AtomicReference<>();
            McpStartup startup = new McpStartup(executor, List::of, server -> {
                connectedServer.set(server);
                return new TestMcpSession();
            });

            List<DiscoveredServer> result = startup.discover().get(2, TimeUnit.SECONDS);

            then(result).isEmpty();
            then(connectedServer.get()).isNull();
        }
    }

    @Test
    void connection_failures_are_reported_to_the_caller() throws Exception {
        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            IllegalStateException failure = new IllegalStateException("server unavailable");
            McpStartup startup = new McpStartup(executor, List::of, server -> {
                throw failure;
            });
            DiscoveredServer server = new DiscoveredServer("Uzzo", "127.0.0.1", 8990, "/mcp", "");

            Throwable reported = null;
            try {
                startup.connect(server).get(2, TimeUnit.SECONDS);
            } catch (ExecutionException e) {
                reported = e.getCause();
            }

            then(reported).isSameAs(failure);
        }
    }

    @Test
    void connects_to_a_url_and_registers_viber_on_a_background_executor() throws Exception {
        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            TestMcpSession session = new TestMcpSession();
            AtomicReference<URI> connectedUrl = new AtomicReference<>();
            AtomicReference<Thread> connectionThread = new AtomicReference<>();
            McpStartup startup = new McpStartup(executor, List::of, ignored -> {
                throw new AssertionError("discovered-server connector must not be used");
            }, () -> Path.of("/work/acme"), url -> {
                connectedUrl.set(url);
                connectionThread.set(Thread.currentThread());
                return session;
            });

            McpStartup.Connection result = startup.connect(URI.create("http://localhost:8990/mcp")).get(2, TimeUnit.SECONDS);

            then(result.session()).isSameAs(session);
            then(result.registrationStatus()).isEqualTo(McpStartup.RegistrationStatus.GRANTED);
            then(connectedUrl.get()).isEqualTo(URI.create("http://localhost:8990/mcp"));
            then(connectionThread.get()).isNotSameAs(Thread.currentThread());
            then(session.agentName).isEqualTo("Viber");
            then(session.grants).containsExactly(
                "fs:rw:/work/acme",
                "https:r:/",
                "userinfo:r:/");
        }
    }

    private static final class TestMcpSession implements McpSession {
        private boolean grantAccepted = true;
        private final java.util.Set<String> denied = new java.util.HashSet<>();
        private Exception registrationFailure;
        private String agentName;
        private String agentId;
        private Path baseDirectory;
        private List<String> grants;
        private Thread registrationThread;

        @Override
        public ToolProvider toolProvider() {
            return request -> ToolProviderResult.builder().build();
        }

        @Override
        public java.util.Set<String> registerAgent(String name, String id, Path basedir, List<String> requestedGrants) throws Exception {
            registrationThread = Thread.currentThread();
            agentName = name;
            agentId = id;
            baseDirectory = basedir;
            grants = requestedGrants;
            if (registrationFailure != null) {
                throw registrationFailure;
            }
            if (!grantAccepted) {
                return java.util.Set.of();
            }
            final java.util.Set<String> accepted = new java.util.LinkedHashSet<>(requestedGrants);
            accepted.removeAll(denied);
            return accepted;
        }

        @Override
        public void close() {
        }
    }

    @Test
    void base_directory_is_the_given_project_directory_normalized() {
        then(new McpStartup(Path.of("/work/acme/../acme")).baseDirectory()).isEqualTo(Path.of("/work/acme"));
    }

    // ------------------------------------------------------------ Maven builds

    private McpStartup.Connection register(final TestMcpSession session, final boolean maven) throws Exception {
        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            McpStartup startup = new McpStartup(executor, List::of, ignored -> session, () -> Path.of("/work/acme"));
            startup.mavenBuilds(() -> maven);
            return startup.connect(new DiscoveredServer("Uzzo", "127.0.0.1", 8990, "/mcp", "")).get(2, TimeUnit.SECONDS);
        }
    }

    @Test
    void requests_maven_builds_when_they_are_allowed() throws Exception {
        TestMcpSession session = new TestMcpSession();

        register(session, true);

        then(session.grants).containsExactly("fs:rw:/work/acme", "https:r:/", "userinfo:r:/", "process:e:mvn");
    }

    @Test
    void does_not_request_maven_builds_when_they_are_not_allowed() throws Exception {
        TestMcpSession session = new TestMcpSession();

        register(session, false);

        then(session.grants).containsExactly("fs:rw:/work/acme", "https:r:/", "userinfo:r:/");
    }

    @Test
    void reads_the_maven_setting_at_each_registration() throws Exception {
        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            TestMcpSession session = new TestMcpSession();
            java.util.concurrent.atomic.AtomicBoolean allowed = new java.util.concurrent.atomic.AtomicBoolean(false);
            McpStartup startup = new McpStartup(executor, List::of, ignored -> session, () -> Path.of("/work/acme"));
            startup.mavenBuilds(allowed::get);
            DiscoveredServer server = new DiscoveredServer("Uzzo", "127.0.0.1", 8990, "/mcp", "");

            startup.connect(server).get(2, TimeUnit.SECONDS);
            then(session.grants).doesNotContain("process:e:mvn");

            allowed.set(true);
            startup.connect(server).get(2, TimeUnit.SECONDS);
            then(session.grants).contains("process:e:mvn");
        }
    }

    @Test
    void a_denied_maven_grant_alone_is_not_a_denial() throws Exception {
        TestMcpSession session = new TestMcpSession();
        session.denied.add("process:e:mvn");

        then(register(session, true).registrationStatus()).isEqualTo(McpStartup.RegistrationStatus.GRANTED);
    }

    @Test
    void another_denied_grant_is_a_denial_even_with_maven_allowed() throws Exception {
        TestMcpSession session = new TestMcpSession();
        session.denied.add("fs:rw:/work/acme");

        then(register(session, true).registrationStatus()).isEqualTo(McpStartup.RegistrationStatus.DENIED);
    }

    @Test
    void a_registration_refused_because_of_maven_is_reported_as_unsupported() throws Exception {
        TestMcpSession session = new TestMcpSession();
        session.registrationFailure = new IllegalStateException("unknown grant 'process:e:mvn'");

        McpStartup.Connection connection = register(session, true);

        then(connection.registrationStatus()).isEqualTo(McpStartup.RegistrationStatus.MAVEN_UNSUPPORTED);
        then(connection.session()).isSameAs(session);
    }

    @Test
    void another_registration_failure_with_maven_requested_stays_a_failure() throws Exception {
        TestMcpSession session = new TestMcpSession();
        session.registrationFailure = new IllegalStateException("registration rejected");

        then(register(session, true).registrationStatus()).isEqualTo(McpStartup.RegistrationStatus.FAILED);
    }

    @Test
    void a_failure_naming_maven_when_it_was_not_requested_stays_a_failure() throws Exception {
        TestMcpSession session = new TestMcpSession();
        session.registrationFailure = new IllegalStateException("unknown grant 'process:e:mvn'");

        then(register(session, false).registrationStatus()).isEqualTo(McpStartup.RegistrationStatus.FAILED);
    }
}
