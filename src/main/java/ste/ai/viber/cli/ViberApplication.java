package ste.ai.viber.cli;

import java.util.List;
import java.util.logging.Logger;
import javafx.application.HostServices;
import javafx.application.Application;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Screen;
import javafx.stage.Stage;
import ste.ai.viber.actor.Actor;
import ste.ai.viber.actor.ChatModels;
import ste.ai.viber.actor.LangChain4jActor;
import ste.ai.viber.actor.StdInStdOutActor;
import ste.ai.viber.cli.command.CLIOptions;
import atlantafx.base.theme.NordLight;
import dev.langchain4j.model.chat.StreamingChatModel;
import picocli.CommandLine;

import java.io.InputStreamReader;
import java.nio.file.Paths;

import ste.ai.viber.renderer.StringRenderer;
import ste.llm.chat.model.Conversation;
import ste.llm.tools.FileSystemTools;
import ste.llm.tools.InputTool;

public class ViberApplication extends Application {

    private static final Logger LOG = Logger.getLogger(ViberApplication.class.getName());
    private MainAppController mainAppController;

    public static HostServices HOST = null;

    @Override
    public void start(Stage primaryStage) {
        Application.setUserAgentStylesheet(new NordLight().getUserAgentStylesheet());

        String[] args = getParameters().getRaw().toArray(new String[0]);
        CLIOptions options = new CLIOptions();
        CommandLine cmd = new CommandLine(options);
        try {
            cmd.parseArgs(args);
        } catch (CommandLine.ParameterException e) {
            System.err.println(e.getMessage());
            cmd.usage(System.err);
            System.exit(1);
            return;
        }

        HOST = getHostServices();

        primaryStage.setTitle("Viber");

        if (options.isGui()) {
            startGuiMode(primaryStage, options);
            return;
        }

        startCLI(primaryStage, options);
    }

    private void startGuiMode(Stage primaryStage, CLIOptions options) {
        try {
            Conversation conversation = new Conversation();

            MainAppWindow window = new MainAppWindow(conversation, options, primaryStage);
            mainAppController = window.getController();
            primaryStage.setScene(newScene(window.getRoot()));
            configureMainWindow(primaryStage, Screen.getPrimary().getVisualBounds());
            primaryStage.show();
            mainAppController.startMcp();

            if (options.isShowLog()) {
                ste.ai.viber.log.LogViewerWindow.show();
            }
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            if (e.getCause() != null) {
                System.err.println("Cause: " + e.getCause().getMessage());
                e.getCause().printStackTrace(System.err);
            } else {
                e.printStackTrace(System.err);
            }
            System.exit(1);
        }
    }

    private void startCLI(Stage primaryStage, CLIOptions options) {
        try {
            Actor actor = createCliActor(options);
            Conversation conversation = actor.conversation();

            if (options.isShowLog()) {
                ste.ai.viber.log.LogViewerWindow.show();
            }

            ViberCLI cli = new ViberCLI(actor, conversation, new StringRenderer(), new InputStreamReader(System.in));
            new Thread(cli::start).start();
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            if (e.getCause() != null) {
                System.err.println("Cause: " + e.getCause().getMessage());
                e.getCause().printStackTrace(System.err);
            } else {
                e.printStackTrace(System.err);
            }
            System.exit(1);
        }
    }

    private Actor createCliActor(CLIOptions options) {
        if (options.isEcho()) {
            return new StdInStdOutActor();
        }

        StreamingChatModel chatModel = ChatModels.openAi(options.endpoint(), options.key(), options.model());

        try {
            return new LangChain4jActor(
                chatModel,
                List.of(new InputTool(), new FileSystemTools(Paths.get(System.getProperty("user.dir")))),
                options.systemPrompt()
            );
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize actor tools", e);
        }
    }

    public static void main(String[] args) {
        Application.launch(ViberApplication.class, args);
    }

    private static final java.time.Duration EXIT_GRACE = java.time.Duration.ofSeconds(3);

    /** Ends the process once the application stopped; replaceable for tests. */
    Runnable exit = () -> System.exit(0);

    @Override
    public void stop() {
        if (mainAppController != null) {
            mainAppController.closeMcpSession();
        }
        // the MCP client (discovery, connection) leaves non-daemon threads that keep the process alive
        // after the last window is closed: the application is done at this point
        // if the process is still alive a few seconds after stopping, something keeps it running: say what, then exit
        final Thread watchdog = new Thread(() -> {
            try {
                Thread.sleep(EXIT_GRACE.toMillis());
            } catch (InterruptedException x) {
                return;
            }
            logLiveThreads();
            exit.run();
        }, "exit-watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
    }

    // names the non-daemon threads still alive when the application stops: they are what keeps the process running
    private static void logLiveThreads() {
        final java.util.logging.Logger log = java.util.logging.Logger.getLogger(ViberApplication.class.getName());
        Thread.getAllStackTraces().forEach((thread, stack) -> {
            if (thread.isAlive() && !thread.isDaemon() && thread != Thread.currentThread()) {
                final StringBuilder frames = new StringBuilder();
                for (int i = 0; i < Math.min(stack.length, 10); i++) {
                    frames.append("\n    at ").append(stack[i]);
                }
                log.log(java.util.logging.Level.INFO, "non-daemon thread still alive at exit: {0} ({1}){2}",
                    new Object[] {thread.getName(), thread.getState(), frames});
            }
        });
    }

    // --------------------------------------------------------- private methods

    private Scene newScene(final Parent parent) {
        final Scene scene = new Scene(parent, 800, 600);

        scene.getStylesheets().addAll(
            "/ste/ai/viber/ui/viber.css"
        );

        return scene;
    }

    static void configureMainWindow(Stage stage, Rectangle2D screenBounds) {
        double width = 800;
        double height = screenBounds.getHeight() - 50;
        stage.setWidth(width);
        stage.setHeight(height);
        stage.setX(screenBounds.getMinX() + (screenBounds.getWidth() - width) / 2);
        stage.setY(screenBounds.getMinY() + 25);
    }
}
