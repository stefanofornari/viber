package ste.ai.viber.cli;

import java.net.URI;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.BDDAssertions.then;

class ProjectWindowLauncherTest {

    private static final Path BETA = Path.of("/work/beta");

    private ProjectWindowLauncher launcher(final String... arguments) {
        return new ProjectWindowLauncher("/jdk/bin/java", List.of("-Xmx1g"), "a.jar:b.jar", List.of(arguments));
    }

    @Test
    void command_runs_viber_with_the_same_java_options_and_classpath() {
        then(launcher("--gui").command(BETA, null)).containsExactly(
            "/jdk/bin/java", "-Xmx1g", "-cp", "a.jar:b.jar", "ste.ai.viber.Main",
            "--gui", "--project", "/work/beta");
    }

    @Test
    void command_replaces_the_project_and_keeps_the_other_options() {
        then(launcher("--gui", "--project", "/work/acme", "--model", "m1").command(BETA, null))
            .endsWith("ste.ai.viber.Main", "--gui", "--model", "m1", "--project", "/work/beta");
        then(launcher("--project=/work/acme", "--gui").command(BETA, null))
            .endsWith("ste.ai.viber.Main", "--gui", "--project", "/work/beta");
    }

    @Test
    void command_connects_to_the_given_server_instead_of_the_one_given_at_startup() {
        final URI current = URI.create("http://b:8990/mcp");

        then(launcher("--gui", "--mcp", "http://a:8990/mcp").command(BETA, current))
            .endsWith("ste.ai.viber.Main", "--gui", "--mcp", "http://b:8990/mcp", "--project", "/work/beta");
        then(launcher("--mcp=http://a:8990/mcp", "--gui").command(BETA, current))
            .endsWith("ste.ai.viber.Main", "--gui", "--mcp", "http://b:8990/mcp", "--project", "/work/beta");
    }

    @Test
    void command_keeps_the_startup_server_when_no_server_is_given() {
        then(launcher("--gui", "--mcp", "http://a:8990/mcp").command(BETA, null))
            .endsWith("--gui", "--mcp", "http://a:8990/mcp", "--project", "/work/beta");
    }
}
