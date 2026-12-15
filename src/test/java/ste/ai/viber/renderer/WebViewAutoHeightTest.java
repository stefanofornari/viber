package ste.ai.viber.renderer;

import java.util.concurrent.TimeUnit;
import javafx.scene.Scene;
import javafx.scene.layout.Pane;
import javafx.scene.web.WebView;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.testfx.util.WaitForAsyncUtils;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenThrownBy;

@org.junit.jupiter.api.extension.ExtendWith(ste.ai.viber.cli.TestNameLogger.class)
class WebViewAutoHeightTest extends org.testfx.framework.junit5.ApplicationTest {

    // like the pages of the markdown library: standards mode, so the page is as high as its content
    private static final String DOCTYPE = "<!DOCTYPE html>";
    private static final String LONG_TEXT = "lorem ipsum dolor sit amet ".repeat(120);

    private Pane pane;
    private WebView view;

    @Override
    public void start(Stage stage) {
        pane = new Pane();
        view = new WebView();
        view.setPrefHeight(0);
        pane.getChildren().add(view);
        stage.setScene(ste.ai.viber.test.FXTestSupport.styled(new Scene(pane, 900, 600)));
        stage.show();
    }

    @Test
    void height_follows_the_content_after_the_load() throws Exception {
        interact(() -> {
            new WebViewAutoHeight(view, "test");
            view.setPrefWidth(400);
            view.getEngine().loadContent(DOCTYPE + "<html><body><p>short</p></body></html>");
        });
        waitForHeight(10);
        final double shortHeight = view.getPrefHeight();

        interact(() -> view.getEngine().loadContent(DOCTYPE + "<html><body>" + "<p>line</p>".repeat(60) + "</body></html>"));
        waitForHeight(shortHeight + 100);

        then(shortHeight).isBetween(10.0, 120.0);
        then(view.getPrefHeight()).isGreaterThan(shortHeight + 100);
    }

    @Test
    void height_is_measured_again_when_the_width_changes_in_both_directions() throws Exception {
        interact(() -> {
            new WebViewAutoHeight(view, "test");
            view.setPrefWidth(200);
            view.getEngine().loadContent(DOCTYPE + "<html><body><p>" + LONG_TEXT + "</p></body></html>");
        });
        waitForHeight(10);
        final double narrow = view.getPrefHeight();

        interact(() -> view.setPrefWidth(800));
        waitUntil(() -> view.getPrefHeight() < narrow - 20);
        final double wide = view.getPrefHeight();

        interact(() -> view.setPrefWidth(200));
        waitUntil(() -> view.getPrefHeight() > wide + 20);

        then(wide).isLessThan(narrow);
        then(view.getPrefHeight()).isGreaterThan(wide);
    }

    @Test
    void height_does_not_stay_inflated_when_the_view_is_taller_than_the_content() throws Exception {
        interact(() -> {
            new WebViewAutoHeight(view, "test");
            view.setPrefWidth(400);
            view.setPrefHeight(900);
            view.getEngine().loadContent(DOCTYPE + "<html><body><p>short</p></body></html>");
        });

        waitUntil(() -> view.getPrefHeight() < 300);
    }

    @Test
    void height_is_limited_so_that_the_view_can_always_be_painted() throws Exception {
        interact(() -> {
            new WebViewAutoHeight(view, "test");
            view.setPrefWidth(400);
            view.getEngine().loadContent(DOCTYPE + "<html><body><div style=\"height:40000px\">tall</div></body></html>");
        });

        waitForHeight(1000);

        then(view.getPrefHeight()).isLessThanOrEqualTo(WebViewAutoHeight.MAX_TEXTURE_HEIGHT);
        then(view.getPrefHeight()).isGreaterThan(1000);
    }

    @Test
    void page_text_has_the_size_of_the_labels_of_the_ui() throws Exception {
        interact(() -> {
            new WebViewAutoHeight(view, "test");
            view.setPrefWidth(400);
            view.getEngine().loadContent(DOCTYPE + "<html><body><p>text</p></body></html>");
        });
        waitForHeight(10);

        final java.util.concurrent.atomic.AtomicReference<Object> size = new java.util.concurrent.atomic.AtomicReference<>();
        interact(() -> size.set(view.getEngine().executeScript("getComputedStyle(document.body).fontSize")));

        then(size.get()).isEqualTo("13px");
    }

    @Test
    void blank_label_is_rejected() {
        thenThrownBy(() -> new WebViewAutoHeight(view, " ")).isInstanceOf(IllegalArgumentException.class);
    }

    private void waitForHeight(double above) throws Exception {
        waitUntil(() -> view.getPrefHeight() > above);
    }

    private void waitUntil(java.util.concurrent.Callable<Boolean> condition) throws Exception {
        WaitForAsyncUtils.waitFor(10, TimeUnit.SECONDS, condition);
    }
}
