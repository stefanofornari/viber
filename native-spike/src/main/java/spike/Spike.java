package spike;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.concurrent.Worker;
import javafx.scene.Scene;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.stage.Stage;
import javafx.animation.PauseTransition;
import javafx.util.Duration;
import netscape.javascript.JSObject;

/**
 * Tries, in a native image, what Viber does with a WebView: render a page,
 * measure it with JavaScript and call Java back from JavaScript (as LogViewer
 * does). Exits with 0 if it all works.
 */
public class Spike extends Application {

    public static final class Bridge {
        String received;

        public void hello(final String message) {
            received = message;
        }
    }

    // a field: JavaScript only holds a weak reference to the Java object
    private final Bridge bridge = new Bridge();

    public static void main(final String[] args) {
        launch(args);
    }

    @Override
    public void start(final Stage stage) {
        final WebView view = new WebView();
        final WebEngine engine = view.getEngine();
        engine.getLoadWorker().stateProperty().addListener((o, was, state) -> {
            if (state == Worker.State.FAILED) {
                fail("page load failed");
            } else if (state == Worker.State.SUCCEEDED) {
                try {
                    final Object height = engine.executeScript(
                        "Math.ceil(document.documentElement.getBoundingClientRect().height)");
                    check(((Number) height).intValue() > 0, "measured height " + height);
                    final JSObject window = (JSObject) engine.executeScript("window");
                    window.setMember("mainController", bridge);
                    engine.executeScript("mainController.hello('from javascript')");
                    check("from javascript".equals(bridge.received), "JavaScript to Java call");
                    System.out.println("spike passed");
                    System.exit(0);
                } catch (Throwable x) {
                    x.printStackTrace();
                    fail(x.toString());
                }
            }
        });
        engine.loadContent("<html><body><h1>Viber</h1><p>native</p></body></html>");
        stage.setScene(new Scene(view, 400, 300));
        stage.show();

        final PauseTransition timeout = new PauseTransition(Duration.seconds(30));
        timeout.setOnFinished(e -> fail("timed out"));
        timeout.play();
    }

    private static void check(final boolean ok, final String what) {
        if (!ok) {
            fail(what);
        }
        System.out.println("ok: " + what);
    }

    private static void fail(final String message) {
        System.err.println("spike failed: " + message);
        System.exit(1);
    }
}
