/*
 * Copyright 2026 the original author or authors from the Viber project
 * (https://stefanofornari.github.io/viber).
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package ste.ai.viber.cli;

import static org.assertj.core.api.BDDAssertions.then;

import java.net.URI;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;
import org.testfx.util.WaitForAsyncUtils;

import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import ste.uzzo.mcp.client.DiscoveredServer;

@org.junit.jupiter.api.extension.ExtendWith(TestNameLogger.class)
class McpServerDialogTest extends ApplicationTest {

    private static final URI DEFAULT_URL = URI.create("http://localhost:8990/mcp");
    private static final DiscoveredServer SERVER = new DiscoveredServer("Uzzo", "127.0.0.1", 8990, "/mcp", "");

    private McpServerDialog dialog(URI defaultUrl) {
        AtomicReference<McpServerDialog> ref = new AtomicReference<>();
        interact(() -> {
            McpServerDialog dialog = new McpServerDialog(null, defaultUrl);
            dialog.show();
            ref.set(dialog);
        });
        return ref.get();
    }

    private RadioButton discovered(McpServerDialog d) {
        return (RadioButton) d.getDialogPane().lookup("#mcpSourceDiscovered");
    }

    private RadioButton url(McpServerDialog d) {
        return (RadioButton) d.getDialogPane().lookup("#mcpSourceUrl");
    }

    private TextField field(McpServerDialog d) {
        return (TextField) d.getDialogPane().lookup("#mcpUrlField");
    }

    private Button connect(McpServerDialog d) {
        return (Button) d.getDialogPane().lookupButton(ButtonType.OK);
    }

    private void type(McpServerDialog d, String text) {
        interact(() -> {
            url(d).setSelected(true);
            field(d).setText(text);
        });
    }

    @Test
    void offers_a_discovered_and_a_url_source_and_a_connect_button() {
        McpServerDialog d = dialog(null);

        then(discovered(d).getText()).isEqualTo("Discovered");
        then(url(d).getText()).isEqualTo("URL");
        then(connect(d).getText()).isEqualTo("Connect");
    }

    @Test
    void without_a_default_discovered_is_selected_and_the_url_field_is_empty_and_disabled() {
        McpServerDialog d = dialog(null);

        then(discovered(d).isSelected()).isTrue();
        then(field(d).getText()).isEmpty();
        then(field(d).isDisabled()).isTrue();
    }

    @Test
    void with_a_default_url_the_url_source_is_selected_and_filled() {
        McpServerDialog d = dialog(DEFAULT_URL);

        then(url(d).isSelected()).isTrue();
        then(field(d).getText()).isEqualTo("http://localhost:8990/mcp");
        then(field(d).isDisabled()).isFalse();
        then(connect(d).isDisabled()).isFalse();
    }

    @Test
    void connect_returns_the_entered_url() {
        McpServerDialog d = dialog(null);

        type(d, "https://example.com:9000/mcp");
        then(connect(d).isDisabled()).isFalse();
        interact(connect(d)::fire);

        then(d.getResult().url()).isEqualTo(URI.create("https://example.com:9000/mcp"));
        then(d.getResult().server()).isNull();
    }

    @Test
    void an_invalid_url_is_flagged_inline_and_connect_is_disabled() {
        McpServerDialog d = dialog(null);

        type(d, "localhost:8990");

        then(connect(d).isDisabled()).isTrue();
        then(field(d).getStyleClass()).contains("danger");
        then(d.getDialogPane().lookup("#mcpUrlError").isVisible()).isTrue();

        type(d, "http://localhost:8990/mcp");

        then(connect(d).isDisabled()).isFalse();
        then(field(d).getStyleClass()).doesNotContain("danger");
        then(d.getDialogPane().lookup("#mcpUrlError").isVisible()).isFalse();
    }

    @Test
    void an_empty_url_disables_connect_without_a_message() {
        McpServerDialog d = dialog(null);

        type(d, "");

        then(connect(d).isDisabled()).isTrue();
        then(d.getDialogPane().lookup("#mcpUrlError").isVisible()).isFalse();
    }

    @Test
    void the_url_can_be_used_while_discovery_is_running() {
        McpServerDialog d = dialog(null);

        then(d.getDialogPane().lookup("#mcpDiscoveryProgress").isVisible()).isTrue();
        type(d, "http://localhost:8990/mcp");

        then(connect(d).isDisabled()).isFalse();
    }

    @Test
    void discovered_servers_enable_the_choice_and_connect_returns_the_server() {
        McpServerDialog d = dialog(null);

        interact(() -> d.showServers(List.of(SERVER)));
        then(connect(d).isDisabled()).isFalse();
        interact(connect(d)::fire);

        then(d.getResult().server()).isEqualTo(SERVER);
        then(d.getResult().url()).isNull();
    }

    @Test
    void discovery_results_do_not_take_the_url_source_away_from_the_user() {
        McpServerDialog d = dialog(DEFAULT_URL);

        interact(() -> d.showServers(List.of(SERVER)));

        then(url(d).isSelected()).isTrue();
        then(((ComboBox<?>) d.getDialogPane().lookup("#mcpServerChoices")).isDisabled()).isTrue();
        interact(() -> discovered(d).setSelected(true));
        then(((ComboBox<?>) d.getDialogPane().lookup("#mcpServerChoices")).isDisabled()).isFalse();
        then(connect(d).isDisabled()).isFalse();
    }

    @Test
    void no_servers_found_tells_to_enter_a_url_and_selects_it() {
        McpServerDialog d = dialog(null);

        interact(d::showNoServers);

        Label status = (Label) d.getDialogPane().lookup("#mcpDiscoveryStatus");
        then(status.getText()).contains(McpServerDialog.NO_SERVERS_TEXT).containsIgnoringCase("enter a url");
        then(url(d).isSelected()).isTrue();
        then(d.getDialogPane().lookup("#mcpDiscoveryProgress").isVisible()).isFalse();
    }

    @Test
    void a_failed_discovery_selects_the_url_too() {
        McpServerDialog d = dialog(null);

        interact(() -> d.showFailure("boom"));

        then(url(d).isSelected()).isTrue();
        then(((Label) d.getDialogPane().lookup("#mcpDiscoveryStatus")).getText()).contains("boom");
    }

    @Test
    void the_startup_chooser_has_no_url_source() {
        AtomicReference<McpServerDialog> ref = new AtomicReference<>();
        interact(() -> {
            McpServerDialog d = new McpServerDialog(null);
            d.show();
            d.showServers(List.of(SERVER));
            ref.set(d);
        });
        WaitForAsyncUtils.waitForFxEvents();

        then(ref.get().getDialogPane().lookup("#mcpSourceUrl")).isNull();
        interact(connect(ref.get())::fire);
        then(ref.get().getResult().server()).isEqualTo(SERVER);
    }
}
