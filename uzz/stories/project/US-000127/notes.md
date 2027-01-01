# Notes — US-000127

- `ProjectWindowLauncher` builds the command from `ProcessHandle` (Java executable), the runtime's input arguments (JVM options), `java.class.path` and `CLIOptions.arguments()` (the launch options as typed).
- The new process inherits the standard streams, as an unread pipe would block it. When Viber runs in a terminal, interrupting it there also stops the windows opened from it.
- The URL of a discovered server is `DiscoveredServer.endpoint()`; the controller keeps the URL of the current session for the new window.
- Only a failure to start the process is reported by the current window; errors of the new Viber are its own.
- Not verified with the project build: `ProjectWindowLauncher` was run on JDK 21, controller changes and JUnit tests were not compiled. Run `mvn test`.
