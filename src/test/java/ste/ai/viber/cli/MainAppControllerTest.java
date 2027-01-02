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

import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.Parent;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DialogPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.SplitPane;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Modality;
import javafx.stage.Window;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.testfx.util.WaitForAsyncUtils;
import ste.ai.viber.cli.command.CLIOptions;
import ste.ai.viber.renderer.ChatCanvas;
import ste.ai.viber.renderer.GUIRenderer;
import ste.ai.viber.renderer.QuestionsPane;
import ste.ai.viber.renderer.QuestionsPane.Question;
import ste.ai.viber.actor.Actor;
import ste.ai.viber.actor.CancellableActor;
import ste.ai.viber.mcp.McpSession;
import ste.ai.viber.mcp.McpStartup;
import dev.langchain4j.service.tool.ToolProvider;
import dev.langchain4j.service.tool.ToolProviderResult;
import dev.langchain4j.agent.tool.ToolSpecification;
import ste.fx.control.radialmenu.RadialMenu;
import ste.uzzo.mcp.client.DiscoveredServer;
import ste.llm.chat.model.Chat;
import ste.llm.chat.model.Conversation;
import ste.llm.chat.model.ErrorMessage;
import ste.llm.chat.model.PromptMessage;
import ste.llm.chat.model.ReplyMessage;
import ste.llm.chat.model.ToolInvocationMessage;
import ste.llm.tools.InvocationJSONObject;
import ste.uzzo.mcp.client.ServerUnavailableException;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.within;
import static org.assertj.core.api.BDDAssertions.then;

@ExtendWith(TestNameLogger.class)
class MainAppControllerTest extends org.testfx.framework.junit5.ApplicationTest {

    private Stage stage;

    @TempDir
    Path tmp;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        ViberApplication.HOST = new javafx.application.HostServices();
        stage.setScene(new Scene(new VBox(), 700, 500));
        stage.show();
    }

    @Test
    void controller_has_actor_menu() {
        MainAppController controller = loadController(null);
        WaitForAsyncUtils.waitForFxEvents();

        MenuBar menuBar = (MenuBar) controller.getRoot().lookup(".menu-bar");
        then(menuBar).isNotNull();

        Menu actorMenu = menuBar.getMenus().stream()
            .filter(m -> "Actor".equals(m.getText()))
            .findFirst()
            .orElse(null);
        then(actorMenu).isNotNull();
    }

    @Test
    void startup_connects_to_a_single_discovered_mcp_server_automatically() throws Exception {
        MainAppController controller = loadController(null);
        DiscoveredServer server = new DiscoveredServer("Uzzo", "127.0.0.1", 8990, "/mcp", "");
        AtomicReference<DiscoveredServer> connectedServer = new AtomicReference<>();
        CountDownLatch connected = new CountDownLatch(1);

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            controller.mcpStartup(new McpStartup(executor, () -> List.of(server), selected -> {
                connectedServer.set(selected);
                connected.countDown();
                return testMcpSession();
            }));

            interact(controller::discoverMcpServers);
            then(connected.await(2, TimeUnit.SECONDS)).isTrue();
            WaitForAsyncUtils.waitForFxEvents();
        }

        then(connectedServer.get()).isSameAs(server);
    }

    @Test
    void connected_server_replaces_scope_actor_filesystem_tools() throws Exception {
        CLIOptions options = new CLIOptions();
        options.key("test-key");
        MainAppController controller = loadController(options);
        DiscoveredServer server = new DiscoveredServer("Uzzo", "127.0.0.1", 8990, "/mcp", "");
        CountDownLatch registered = new CountDownLatch(1);
        ToolProvider serverTools = request -> ToolProviderResult.builder()
            .add(ToolSpecification.builder().name("search_project").description("Search project files").build(), (toolRequest, memoryId) -> "found")
            .build();

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            controller.mcpStartup(new McpStartup(executor, () -> List.of(server), selected -> {
                McpSession session = testMcpSession(true, null, new AtomicBoolean(), serverTools, registered);
                return session;
            }));

            interact(controller::discoverMcpServers);
            then(registered.await(2, TimeUnit.SECONDS)).isTrue();
            WaitForAsyncUtils.waitForFxEvents();

            AtomicReference<ste.ai.viber.actor.ScopeActor> actor = new AtomicReference<>();
            interact(() -> actor.set(controller.createScopeActor()));
            then(actor.get()).isNotNull();
            then(actor.get().fileSystemTools()).isNull();
            interact(controller::closeMcpSession);
        }
    }

    @Test
    void startup_keeps_the_builtin_setup_when_discovery_finds_no_server() throws Exception {
        MainAppController controller = loadController(null);
        AtomicBoolean connectionAttempted = new AtomicBoolean();
        CountDownLatch discoveryFinished = new CountDownLatch(1);

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            controller.mcpStartup(new McpStartup(executor, () -> {
                discoveryFinished.countDown();
                return List.of();
            }, selected -> {
                connectionAttempted.set(true);
                return testMcpSession();
            }));

            interact(controller::discoverMcpServers);
            then(discoveryFinished.await(2, TimeUnit.SECONDS)).isTrue();
            WaitForAsyncUtils.waitForFxEvents();
        }

        then(connectionAttempted.get()).isFalse();
        then(controller.getCurrentActorType()).isEqualTo("FXActor");
    }

    @Test
    void startup_keeps_the_builtin_setup_when_connection_fails() throws Exception {
        MainAppController controller = loadController(null);
        DiscoveredServer server = new DiscoveredServer("Uzzo", "127.0.0.1", 8990, "/mcp", "");
        CountDownLatch connectionAttempted = new CountDownLatch(1);

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            controller.mcpStartup(new McpStartup(executor, () -> List.of(server), selected -> {
                connectionAttempted.countDown();
                throw new IllegalStateException("server unavailable");
            }));

            interact(controller::discoverMcpServers);
            then(connectionAttempted.await(2, TimeUnit.SECONDS)).isTrue();
            WaitForAsyncUtils.waitForFxEvents();
        }

        then(controller.getCurrentActorType()).isEqualTo("FXActor");
    }

    @Test
    void startup_reports_denied_access_and_keeps_the_session() throws Exception {
        MainAppController controller = loadController(null);
        DiscoveredServer server = new DiscoveredServer("Uzzo", "127.0.0.1", 8990, "/mcp", "");
        AtomicBoolean sessionClosed = new AtomicBoolean();
        CountDownLatch registered = new CountDownLatch(1);

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            controller.mcpStartup(new McpStartup(executor, () -> List.of(server), selected -> {
                registered.countDown();
                return testMcpSession(false, null, sessionClosed);
            }, () -> Path.of("/work/acme")));

            interact(controller::discoverMcpServers);
            then(registered.await(2, TimeUnit.SECONDS)).isTrue();
            AtomicReference<DialogPane> warning = new AtomicReference<>();
            WaitForAsyncUtils.waitFor(5, TimeUnit.SECONDS, () -> {
                try {
                    warning.set(dialogPaneWithContent("the requested access was denied"));
                    return true;
                } catch (NoSuchElementException e) {
                    return false;
                }
            });
            interact(() -> ((Button) warning.get().lookupButton(ButtonType.OK)).fire());
            interact(controller::closeMcpSession);
        }

        then(sessionClosed.get()).isTrue();
    }

    @Test
    void startup_reports_registration_failure_without_a_success_status() throws Exception {
        MainAppController controller = loadController(null);
        DiscoveredServer server = new DiscoveredServer("Uzzo", "127.0.0.1", 8990, "/mcp", "");
        AtomicBoolean sessionClosed = new AtomicBoolean();
        CountDownLatch registered = new CountDownLatch(1);

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            controller.mcpStartup(new McpStartup(executor, () -> List.of(server), selected -> {
                registered.countDown();
                return testMcpSession(false, new IllegalStateException("server rejected"), sessionClosed);
            }, () -> Path.of("/work/acme")));

            interact(controller::discoverMcpServers);
            then(registered.await(2, TimeUnit.SECONDS)).isTrue();
            AtomicReference<DialogPane> warning = new AtomicReference<>();
            WaitForAsyncUtils.waitFor(5, TimeUnit.SECONDS, () -> {
                try {
                    warning.set(dialogPaneWithContent("registration failed: server rejected"));
                    return true;
                } catch (NoSuchElementException e) {
                    return false;
                }
            });
            then(warning.get().getContentText()).doesNotContain("registered successfully");
            interact(() -> ((Button) warning.get().lookupButton(ButtonType.OK)).fire());
            interact(controller::closeMcpSession);
        }

        then(sessionClosed.get()).isTrue();
    }

    @Test
    void startup_reports_a_server_that_does_not_support_maven_builds() throws Exception {
        MainAppController controller = loadController(null);
        DiscoveredServer server = new DiscoveredServer("Uzzo", "127.0.0.1", 8990, "/mcp", "");
        AtomicBoolean sessionClosed = new AtomicBoolean();
        CountDownLatch registered = new CountDownLatch(1);

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            controller.mcpStartup(new McpStartup(executor, () -> List.of(server), selected -> {
                registered.countDown();
                return testMcpSession(false, new IllegalStateException("unknown grant 'process:e:mvn'"), sessionClosed);
            }, () -> Path.of("/work/acme")).mavenBuilds(() -> true));

            interact(controller::discoverMcpServers);
            then(registered.await(2, TimeUnit.SECONDS)).isTrue();
            AtomicReference<DialogPane> warning = new AtomicReference<>();
            WaitForAsyncUtils.waitFor(5, TimeUnit.SECONDS, () -> {
                try {
                    warning.set(dialogPaneWithContent("The server does not support mvn"));
                    return true;
                } catch (NoSuchElementException e) {
                    return false;
                }
            });
            then(warning.get().getContentText()).contains("registration failed");
            interact(() -> ((Button) warning.get().lookupButton(ButtonType.OK)).fire());
            interact(controller::closeMcpSession);
        }

        then(sessionClosed.get()).isTrue();
    }

    @Test
    void startup_stays_disconnected_when_the_user_dismisses_the_server_choice() throws Exception {
        MainAppController controller = loadController(null);
        List<DiscoveredServer> servers = List.of(
            new DiscoveredServer("Uzzo A", "127.0.0.1", 8990, "/mcp", ""),
            new DiscoveredServer("Uzzo B", "127.0.0.1", 8991, "/mcp", "")
        );
        AtomicBoolean connectionAttempted = new AtomicBoolean();

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            controller.mcpStartup(new McpStartup(executor, () -> servers, selected -> {
                connectionAttempted.set(true);
                return testMcpSession();
            }));

            interact(controller::discoverMcpServers);
            AtomicReference<DialogPane> choice = new AtomicReference<>();
            WaitForAsyncUtils.waitFor(5, TimeUnit.SECONDS, () -> {
                try {
                    choice.set(dialogPaneWithContent(McpServerDialog.HEADER_TEXT));
                    return true;
                } catch (NoSuchElementException e) {
                    return false;
                }
            });
            interact(() -> ((Button) choice.get().lookupButton(ButtonType.CANCEL)).fire());
            WaitForAsyncUtils.waitForFxEvents();
        }

        then(connectionAttempted.get()).isFalse();
    }

    @Test
    void startup_connects_only_to_the_server_chosen_from_multiple_results() throws Exception {
        MainAppController controller = loadController(null);
        List<DiscoveredServer> servers = List.of(
            new DiscoveredServer("Uzzo A", "127.0.0.1", 8990, "/mcp", ""),
            new DiscoveredServer("Uzzo B", "127.0.0.1", 8991, "/mcp", "")
        );
        AtomicReference<DiscoveredServer> connectedServer = new AtomicReference<>();
        CountDownLatch connected = new CountDownLatch(1);

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            controller.mcpStartup(new McpStartup(executor, () -> servers, selected -> {
                connectedServer.set(selected);
                connected.countDown();
                return testMcpSession();
            }));

            interact(controller::discoverMcpServers);
            AtomicReference<DialogPane> choice = new AtomicReference<>();
            WaitForAsyncUtils.waitFor(5, TimeUnit.SECONDS, () -> {
                try {
                    choice.set(dialogPaneWithContent(McpServerDialog.HEADER_TEXT));
                    return true;
                } catch (NoSuchElementException e) {
                    return false;
                }
            });
            ComboBox<?> serverChoices = (ComboBox<?>) choice.get().lookup(".combo-box");
            interact(() -> serverChoices.getSelectionModel().select(1));
            interact(() -> ((Button) choice.get().lookupButton(ButtonType.OK)).fire());

            then(connected.await(2, TimeUnit.SECONDS)).isTrue();
            WaitForAsyncUtils.waitForFxEvents();
        }

        then(connectedServer.get()).isSameAs(servers.get(1));
    }

    private McpSession testMcpSession() {
        return testMcpSession(true, null, new AtomicBoolean());
    }

    private McpSession testMcpSession(boolean grantAccepted, Exception registrationFailure, AtomicBoolean sessionClosed) {
        return testMcpSession(grantAccepted, registrationFailure, sessionClosed, request -> ToolProviderResult.builder().build(), null);
    }

    private McpSession testMcpSession(
        boolean grantAccepted,
        Exception registrationFailure,
        AtomicBoolean sessionClosed,
        ToolProvider toolProvider,
        CountDownLatch registered
    ) {
        return new McpSession() {
            @Override
            public ToolProvider toolProvider() {
                return toolProvider;
            }

            @Override
            public java.util.Set<String> registerAgent(String name, String id, Path basedir, List<String> grants) throws Exception {
                if (registered != null) {
                    registered.countDown();
                }
                if (registrationFailure != null) {
                    throw registrationFailure;
                }
                return grantAccepted ? new java.util.LinkedHashSet<>(grants) : java.util.Set.of();
            }

            @Override
            public void close() {
                sessionClosed.set(true);
            }
        };
    }

    @Test
    void main_window_shows_newest_message_on_top_when_no_order_is_stored() throws Exception {
        java.nio.file.Files.deleteIfExists(new ChatSettings().file());

        MainAppController controller = loadController(null);
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.conversation.messageOrder())
            .isEqualTo(ste.ai.viber.renderer.MessageOrder.NEWEST_ON_TOP);
    }

    @Test
    void main_window_uses_the_stored_message_order() throws Exception {
        java.nio.file.Files.deleteIfExists(new ChatSettings().file());
        new ChatSettings().messageOrder(ste.ai.viber.renderer.MessageOrder.NEWEST_AT_BOTTOM);

        MainAppController controller = loadController(null);
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.conversation.messageOrder())
            .isEqualTo(ste.ai.viber.renderer.MessageOrder.NEWEST_AT_BOTTOM);
        java.nio.file.Files.deleteIfExists(new ChatSettings().file());
    }

    @Test
    void main_window_shows_the_viber_logo_pattern_by_default() throws Exception {
        java.nio.file.Files.deleteIfExists(new ChatSettings().file());

        MainAppController controller = loadController(null);
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.conversation.backgroundPattern())
            .isEqualTo(ste.ai.viber.renderer.BackgroundPattern.VIBER_LOGO);
    }

    @Test
    void main_window_uses_the_stored_background_pattern() throws Exception {
        java.nio.file.Files.deleteIfExists(new ChatSettings().file());
        new ChatSettings().backgroundPattern(ste.ai.viber.renderer.BackgroundPattern.DOTS);

        MainAppController controller = loadController(null);
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.conversation.backgroundPattern())
            .isEqualTo(ste.ai.viber.renderer.BackgroundPattern.DOTS);
        java.nio.file.Files.deleteIfExists(new ChatSettings().file());
    }

    @Test
    void main_window_opens_with_an_empty_chat() {
        MainAppController controller = loadController(null);
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.conversation.chats()).hasSize(1);
        then(controller.conversation.chats().get(0).title()).isEqualTo("New chat");
        Button forget = forgetButton(controller.conversation, 0);
        then(forget).isNotNull();
        then(forget.isFocusTraversable()).isFalse();
    }

    @Test
    void usage_label_below_the_radial_shows_the_selected_chat_usage() throws Exception {
        Chat first = new Chat(new PromptMessage("first"));
        Chat second = new Chat(new PromptMessage("second"));
        first.modelName("gpt-4o");
        first.tokenUsage(new ste.llm.chat.model.ChatTokenUsage(54300, 4100, 58400, 42000));
        second.modelName("my-local-model");
        second.tokenUsage(new ste.llm.chat.model.ChatTokenUsage(5000, 10, 5010, 5000));
        MainAppController controller = loadController(new Conversation().addChat(first).addChat(second), null);
        WaitForAsyncUtils.waitForFxEvents();
        StackPane radialSlot = controller.radialSlot;

        then(controller.usageBox.getParent()).isSameAs(radialSlot.getParent());
        then(((javafx.scene.layout.VBox) radialSlot.getParent()).getSpacing()).isPositive();
        then(usageLines(controller)).containsExactly("Model", "gpt-4o-mini", "Context", "5K tokens", "Token usage", "In: 5K tokens", "Out: 10 tokens");

        interact(() -> controller.conversation.select(controller.conversation.chats().get(0)));

        then(usageLines(controller)).containsExactly("Model", "gpt-4o-mini", "Context", "42K tokens", "Token usage", "In: 54.3K tokens", "Out: 4.1K tokens");
        then(controller.usageTooltip.getText()).contains("54300", "128000");
    }

    @Test
    void usage_titles_are_bold() {
        MainAppController controller = loadController(new Conversation().addChat(new Chat(new PromptMessage("first"))), null);
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.usageBox.getChildren())
            .filteredOn(n -> List.of("Model", "Context", "Token usage").contains(((Label) n).getText()))
            .hasSize(3)
            .allSatisfy(n -> then(n.getStyleClass()).contains("usage-title"));
    }

    private List<String> usageLines(MainAppController controller) {
        return controller.usageBox.getChildren().stream().map(n -> ((Label) n).getText()).toList();
    }

    @Test
    void usage_shows_the_model_given_on_the_command_line() {
        CLIOptions options = new CLIOptions();
        options.model("openai/gpt-4o");
        MainAppController controller = loadController(new Conversation().addChat(new Chat(new PromptMessage("first"))), options);
        WaitForAsyncUtils.waitForFxEvents();

        then(usageLines(controller)).startsWith("Model", "openai/gpt-4o", "Context");
    }

    @Test
    void usage_truncates_a_long_model_name_and_shows_it_in_full_in_the_tooltip() {
        final String name = "openrouter/anthropic/claude-a-very-long-model-name-20261230";
        CLIOptions options = new CLIOptions();
        options.model(name);
        MainAppController controller = loadController(new Conversation().addChat(new Chat(new PromptMessage("first"))), options);
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.usageModel.getTextOverrun()).isEqualTo(javafx.scene.control.OverrunStyle.ELLIPSIS);
        then(controller.usageModel.getWidth()).isLessThanOrEqualTo(controller.usageBox.getMaxWidth());
        then(controller.usageModel.getTooltip().getText()).isEqualTo(name);
    }

    @Test
    void usage_label_updates_live_from_a_worker_thread() throws Exception {
        Chat chat = new Chat(new PromptMessage("first"));
        MainAppController controller = loadController(new Conversation().addChat(chat), null);
        WaitForAsyncUtils.waitForFxEvents();
        then(usageLines(controller)).containsExactly("Model", "gpt-4o-mini", "Context", "0 tokens", "Token usage", "In: 0 tokens", "Out: 0 tokens");

        Thread worker = new Thread(() -> chat.tokenUsage(new ste.llm.chat.model.ChatTokenUsage(10, 20, 30, 10)));
        worker.start();
        worker.join();
        WaitForAsyncUtils.waitForFxEvents();

        then(usageLines(controller)).containsExactly("Model", "gpt-4o-mini", "Context", "10 tokens", "Token usage", "In: 10 tokens", "Out: 20 tokens");
    }

    @Test
    void usage_label_is_empty_for_an_empty_chat() {
        MainAppController controller = loadController(new Conversation(), null);
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.usageBox.isVisible()).isFalse();
    }

    @Test
    void prompt_area_tells_which_chat_receives_the_prompt() {
        Conversation conversation = new Conversation()
            .addChat(new Chat(new PromptMessage("first")))
            .addChat(new Chat(new PromptMessage("second")));
        MainAppController controller = loadController(conversation, null);
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.promptTarget.getText()).isEqualTo("To: #2 second");

        interact(() -> controller.conversation.select(controller.conversation.chats().get(0)));

        then(controller.promptTarget.getText()).isEqualTo("To: #1 first");
    }

    @Test
    void main_window_shows_breadcrumbs_and_zoom_above_the_canvas() {
        MainAppController controller = loadController(null);
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.canvasBarSlot.lookup("#breadcrumbs")).isNotNull();
        then(controller.canvasBarSlot.lookup("#zoomIn")).isNotNull();
    }

    @Test
    void confirmed_forget_closes_the_column_and_removes_the_chat_without_messages() {
        Chat forgotten = new Chat(new PromptMessage("Hello"));
        Chat remaining = new Chat(new PromptMessage("World"));
        Conversation conversation = new Conversation().addChat(forgotten).addChat(remaining);
        MainAppController controller = loadController(conversation, null);
        WaitForAsyncUtils.waitForFxEvents();

        Button forgetButton = forgetButton(controller.conversation, 0);
        interact(forgetButton::fire);
        WaitForAsyncUtils.waitForFxEvents();

        AtomicReference<DialogPane> confirmation = new AtomicReference<>();
        interact(() -> confirmation.set(dialogPaneWithContent("completely discarded")));
        then(confirmation.get()).isNotNull();
        then(controller.conversation.chats()).hasSize(2);
        then(conversation.chats()).containsExactly(forgotten, remaining);

        interact(() -> dialogButton(confirmation.get(), "Forget").fire());
        WaitForAsyncUtils.waitForFxEvents();

        then(visibleDialogCount()).isZero();
        then(controller.conversation.chats()).hasSize(1);
        then(conversation.chats()).containsExactly(remaining);
    }

    @Test
    void controller_actor_menu_has_fxactor_and_langchain4j_options() {
        MainAppController controller = loadController(null);
        WaitForAsyncUtils.waitForFxEvents();

        MenuBar menuBar = (MenuBar) controller.getRoot().lookup(".menu-bar");
        Menu actorMenu = menuBar.getMenus().stream()
            .filter(m -> "Actor".equals(m.getText()))
            .findFirst()
            .orElseThrow();

        then(actorMenu.getItems().get(0).getText()).isEqualTo("Manual");
        then(actorMenu.getItems().get(1).getText()).isEqualTo("LLM");
        then(actorMenu.getItems().get(2).getText()).isEqualTo("Scope");
        then(actorMenu.getItems().get(3).getText()).isEqualTo("Story");
        then(actorMenu.getItems().get(4).getText()).isEqualTo("Coding");
    }

    @Test
    void controller_fxactor_selected_by_default() {
        MainAppController controller = loadController(null);
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.getCurrentActorType()).isEqualTo("FXActor");
    }

    @Test
    void controller_switching_to_fxactor_makes_it_active() {
        MainAppController controller = loadController(null);
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.getCurrentActorType()).isEqualTo("FXActor");

        CheckMenuItem langChainItem = (CheckMenuItem) getActorMenuItem(controller, 1);
        interact(() -> {
            langChainItem.setSelected(true);
            langChainItem.fire();
        });
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.getCurrentActorType()).isEqualTo("FXActor");
    }

    @Test
    void controller_langchain4jactor_selection_shows_information_dialog() {
        MainAppController controller = loadController(null);
        WaitForAsyncUtils.waitForFxEvents();

        CheckMenuItem langChainItem = (CheckMenuItem) getActorMenuItem(controller, 1);
        interact(() -> {
            langChainItem.setSelected(true);
            langChainItem.fire();
        });
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.getCurrentActorType()).isEqualTo("FXActor");
    }

    @Test
    void controller_langchain4jactor_switches_when_key_is_provided() {
        CLIOptions options = new CLIOptions();
        options.key("test-key");

        MainAppController controller = loadController(options);
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.getCurrentActorType()).isEqualTo("LangChain4jActor");
    }

    @Test
    void controller_storyactor_switches_when_key_is_provided() {
        CLIOptions options = new CLIOptions();
        options.key("test-key");

        MainAppController controller = loadController(options);
        WaitForAsyncUtils.waitForFxEvents();

        CheckMenuItem storyItem = (CheckMenuItem) getActorMenuItem(controller, 3);
        interact(() -> {
            storyItem.setSelected(true);
            storyItem.fire();
        });
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.getCurrentActorType()).isEqualTo("StoryActor");
        then(controller.isStoryPhaseActive()).isTrue();
        then(controller.isScopePhaseActive()).isFalse();
    }

    @Test
    void menu_activity_switch_keeps_the_selected_chat_and_its_tab() throws Exception {
        CLIOptions options = new CLIOptions();
        options.key("test-key");
        Chat chat = new Chat(new PromptMessage("scope request"));
        chat.addMessage(new ReplyMessage("scope response"));
        List<ste.llm.chat.model.ChatMessage> messages = List.copyOf(chat.messages());
        Chat otherChat = new Chat(new PromptMessage("other chat"));
        MainAppController controller = loadController(
            new Conversation().addChat(chat).addChat(otherChat),
            options
        );
        WaitForAsyncUtils.waitForFxEvents();
        interact(() -> controller.conversation.select(controller.conversation.chats().get(0)));

        CheckMenuItem storyItem = (CheckMenuItem) getActorMenuItem(controller, 3);
        interact(storyItem::fire);
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.getCurrentActorType()).isEqualTo("StoryActor");
        then(controller.conversation.chats()).hasSize(2);
        then(controller.conversation.selectedChat()).isSameAs(chat);
        then(conversationManager(controller).isCurrent(chat)).isTrue();
        then(chat.messages()).containsExactlyElementsOf(messages);
    }

    @Test
    void agent_memory_is_reused_for_same_chat_and_reset_for_a_different_chat() throws Exception {
        CLIOptions options = new CLIOptions();
        options.key("test-key");
        MainAppController controller = loadController(options);
        WaitForAsyncUtils.waitForFxEvents();

        Chat firstChat = new Chat(new PromptMessage("first chat"));
        then(prepareAgentForChat(controller, firstChat)).isTrue();
        Actor firstChatActor = currentActor(controller);
        then(prepareAgentForChat(controller, firstChat)).isTrue();
        then(currentActor(controller)).isSameAs(firstChatActor);

        Chat secondChat = new Chat(new PromptMessage("second chat"));
        then(prepareAgentForChat(controller, secondChat)).isTrue();

        then(currentActor(controller)).isNotSameAs(firstChatActor);
        then(currentActor(controller).conversation().chats()).isEmpty();
    }

    @Test
    void controller_coding_actor_switches_and_shows_phase_indicator() {
        CLIOptions options = new CLIOptions();
        options.key("test-key");
        MainAppController controller = loadController(options);
        WaitForAsyncUtils.waitForFxEvents();

        CheckMenuItem codingItem = (CheckMenuItem) getActorMenuItem(controller, 4);
        interact(() -> {
            codingItem.setSelected(true);
            codingItem.fire();
        });
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.getCurrentActorType()).isEqualTo("CodingActor");
        then(controller.isCodingPhaseActive()).isTrue();
        then(codingItem.isSelected()).isTrue();
    }

    @Test
    void controller_keeps_previous_actor_selected_and_reports_coding_initialization_failure() {
        MainAppController controller = loadController(null);
        CheckMenuItem codingItem = (CheckMenuItem) getActorMenuItem(controller, 4);

        interact(() -> {
            codingItem.setSelected(true);
            codingItem.fire();
        });

        then(controller.getCurrentActorType()).isEqualTo("FXActor");
        then(((CheckMenuItem) getActorMenuItem(controller, 0)).isSelected()).isTrue();
        then(codingItem.isSelected()).isFalse();
        then(hub(controller).getText()).isEqualTo("!");
        then(hub(controller).getTooltip().getText()).contains("API key");
    }

    @Test
    void controller_ask_tools_pane_appears_for_storyactor() {
        CLIOptions options = new CLIOptions();
        options.key("test-key");
        MainAppController controller = loadController(new Conversation(), options);
        WaitForAsyncUtils.waitForFxEvents();

        CheckMenuItem storyItem = (CheckMenuItem) getActorMenuItem(controller, 3);
        interact(() -> {
            storyItem.setSelected(true);
            storyItem.fire();
        });
        WaitForAsyncUtils.waitForFxEvents();

        // Verify StoryActor is active
        then(controller.getCurrentActorType()).isEqualTo("StoryActor");

        // When human() is called with a QuestionsPane (simulating AskTool invocation)
        VBox inputArea = controller.inputArea;
        HBox promptRow = (HBox) inputArea.getChildren().get(0);
        TextArea prompt = (TextArea) promptRow.getChildren().get(1);

        QuestionsPane questionsPane = new QuestionsPane();
        questionsPane.setToolName("AskQuestion");
        interact(() -> controller.human(questionsPane));
        WaitForAsyncUtils.waitForFxEvents();

        // Then the QuestionsPane should be inserted above the prompt
        then(inputArea.getChildren()).hasSize(2);
        then(inputArea.getChildren().get(0)).isSameAs(questionsPane);
        then(inputArea.getChildren().get(1)).isSameAs(promptRow);
        then(promptRow.getChildren().get(1)).isSameAs(prompt);
    }

    @Test
    void fxml_injects_conversation_renderer() {
        MainAppController controller = loadController(null);
        WaitForAsyncUtils.waitForFxEvents();

        SplitPane splitPane = (SplitPane) ((VBox) controller.getRoot()).getChildren().get(1);
        then(controller.conversation.getParent()).isSameAs(splitPane.getItems().get(0));
    }

    @Test
    void fxml_renderer_displays_conversation() {
        Conversation conversation = new Conversation().addChat(new Chat(new PromptMessage("Hello")));
        MainAppController controller = loadController(conversation, null);
        WaitForAsyncUtils.waitForFxEvents();

        SplitPane splitPane = (SplitPane) ((VBox) controller.getRoot()).getChildren().get(1);
        then(controller.conversation.getParent()).isSameAs(splitPane.getItems().get(0));
    }

    @Test
    void main_window_splits_output_and_bottom_input_sections() {
        MainAppController controller = loadController(null);
        VBox root = (VBox) controller.getRoot();
        SplitPane splitPane = (SplitPane) root.getChildren().get(1);

        then(root.getChildren()).hasAtLeastOneElementOfType(SplitPane.class);
        then(splitPane.getItems()).hasSize(2);
        then(controller.conversation.getParent()).isSameAs(splitPane.getItems().get(0));
        then(splitPane.getItems().get(1)).isInstanceOf(VBox.class);
        then(splitPane.getDividerPositions()[0]).isEqualTo(0.75);
    }

    @Test
    void main_window_starts_centered_with_top_and_bottom_margins() {
        double[][] bounds = new double[1][];
        interact(() -> {
            Stage testStage = new Stage();
            ViberApplication.configureMainWindow(testStage, new javafx.geometry.Rectangle2D(100, 50, 1200, 900));
            bounds[0] = new double[]{testStage.getWidth(), testStage.getHeight(), testStage.getX(), testStage.getY()};
            testStage.close();
        });

        then(bounds[0]).containsExactly(800, 850, 300, 75);
    }

    @Test
    void radial_control_is_left_of_prompt_with_four_modes() {
        MainAppController controller = loadController(null);
        layout(controller, 800, 700);

        HBox promptRow = (HBox) controller.getRoot().lookup("#promptRow");
        StackPane radialSlot = (StackPane) controller.getRoot().lookup("#radialSlot");
        RadialMenu radial = radialMenu(controller);

        then(promptRow.getChildren().get(0)).isSameAs(radialSlot.getParent());
        then(((javafx.scene.layout.VBox) radialSlot.getParent()).getChildren().get(0)).isSameAs(radialSlot);
        then(promptRow.getChildren().get(1)).isInstanceOf(TextArea.class);
        then(radialSlot.getChildren().get(0)).isSameAs(radial);
        then(radial.labels()).extracting(javafx.scene.text.Text::getText)
            .containsExactly("Scope", "Story", "Code", "Explore");
    }

    @Test
    void radial_preselects_explore_on_startup() {
        MainAppController controller = loadController(null);
        layout(controller, 800, 700);

        then(controller.getCurrentActorType()).isEqualTo("FXActor");
        then(segmentIsSelected(controller, 3)).isTrue();
    }

    @Test
    void radial_wedge_selects_scope_actor_and_updates_hub() {
        CLIOptions options = new CLIOptions();
        options.key("test-key");
        MainAppController controller = loadController(options);
        layout(controller, 800, 700);

        fireWedge(controller, 0);
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.getCurrentActorType()).isEqualTo("ScopeActor");
        then(segmentIsSelected(controller, 0)).isTrue();
    }

    @Test
    void radial_wedge_selects_story_actor() {
        CLIOptions options = new CLIOptions();
        options.key("test-key");
        MainAppController controller = loadController(options);
        layout(controller, 800, 700);

        fireWedge(controller, 1);
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.getCurrentActorType()).isEqualTo("StoryActor");
    }

    @Test
    void radial_activity_switch_keeps_the_selected_chat_and_its_tab() throws Exception {
        CLIOptions options = new CLIOptions();
        options.key("test-key");
        Chat chat = new Chat(new PromptMessage("scope request"));
        chat.addMessage(new ReplyMessage("scope response"));
        List<ste.llm.chat.model.ChatMessage> messages = List.copyOf(chat.messages());
        MainAppController controller = loadController(new Conversation().addChat(chat), options);
        layout(controller, 800, 700);
        WaitForAsyncUtils.waitForFxEvents();

        fireWedge(controller, 1);
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.getCurrentActorType()).isEqualTo("StoryActor");
        then(controller.conversation.chats()).hasSize(1);
        then(controller.conversation.selectedChat()).isSameAs(chat);
        then(conversationManager(controller).isCurrent(chat)).isTrue();
        then(chat.messages()).containsExactlyElementsOf(messages);
    }

    @Test
    void radial_wedge_selects_coding_actor() {
        CLIOptions options = new CLIOptions();
        options.key("test-key");
        MainAppController controller = loadController(options);
        layout(controller, 800, 700);

        fireWedge(controller, 2);
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.getCurrentActorType()).isEqualTo("CodingActor");
    }

    @Test
    void radial_explore_wedge_selects_langchain4j_actor() {
        CLIOptions options = new CLIOptions();
        options.key("test-key");
        MainAppController controller = loadController(options);
        layout(controller, 800, 700);

        fireWedge(controller, 3);
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.getCurrentActorType()).isEqualTo("LangChain4jActor");
    }

    @Test
    void radial_code_wedge_without_key_preserves_actor_and_reports_failure() {
        MainAppController controller = loadController(null);
        layout(controller, 800, 700);

        fireWedge(controller, 2);
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.getCurrentActorType()).isEqualTo("FXActor");
        then(hub(controller).getText()).isEqualTo("!");
        then(hub(controller).getTooltip().getText()).contains("API key");
        then(segmentIsSelected(controller, 2)).isFalse();
    }

    @Test
    void menu_actor_switch_clears_radial_highlight() {
        CLIOptions options = new CLIOptions();
        options.key("test-key");
        MainAppController controller = loadController(options);
        layout(controller, 800, 700);

        fireWedge(controller, 0);
        WaitForAsyncUtils.waitForFxEvents();
        then(segmentIsSelected(controller, 0)).isTrue();

        CheckMenuItem storyItem = (CheckMenuItem) getActorMenuItem(controller, 3);
        interact(() -> {
            storyItem.setSelected(true);
            storyItem.fire();
        });
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.getCurrentActorType()).isEqualTo("StoryActor");
        then(radialHasNoHighlight(controller)).isTrue();
    }

    @Test
    void menu_manual_and_llm_show_neutral_hub() {
        CLIOptions options = new CLIOptions();
        options.key("test-key");
        MainAppController controller = loadController(options);
        layout(controller, 800, 700);

        fireWedge(controller, 3);
        WaitForAsyncUtils.waitForFxEvents();
        then(hub(controller).getText()).isEqualTo(Constants.LABEL_HUB_NEUTRAL);

        CheckMenuItem llmItem = (CheckMenuItem) getActorMenuItem(controller, 1);
        interact(() -> {
            llmItem.setSelected(true);
            llmItem.fire();
        });
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.getCurrentActorType()).isEqualTo("LangChain4jActor");
        then(hub(controller).getText()).isEqualTo(Constants.LABEL_HUB_NEUTRAL);

        CheckMenuItem manualItem = (CheckMenuItem) getActorMenuItem(controller, 0);
        interact(() -> {
            manualItem.setSelected(true);
            manualItem.fire();
        });
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.getCurrentActorType()).isEqualTo("FXActor");
        then(hub(controller).getText()).isEqualTo(Constants.LABEL_HUB_NEUTRAL);
    }

    @Test
    void radial_has_fixed_size_and_is_top_aligned() {
        MainAppController controller = loadController(null);
        layout(controller, 800, 700);

        TextArea prompt = prompt(controller);
        RadialMenu radial = radialMenu(controller);

        StackPane radialSlot = (StackPane) controller.getRoot().lookup("#radialSlot");

        HBox promptRow = (HBox) controller.getRoot().lookup("#promptRow");

        then(radialSlot.getHeight()).isEqualTo(125.0);
        then(radialSlot.getWidth()).isEqualTo(125.0);
        then(radial.diameter()).isCloseTo(125.0, within(1.0));
        then(radial.labelFontSize()).isEqualTo(11.0);
        then(radial.getWidth()).isCloseTo(radial.getHeight(), within(1.0));
        then(radial.getWidth()).isCloseTo(radial.diameter(), within(1.0));
        then(promptRow.getSpacing()).isEqualTo(10.0);
        then(promptRow.getPadding().getLeft()).isEqualTo(0.0);
        then(promptRow.getAlignment()).isEqualTo(Pos.TOP_LEFT);
        then(radialSlot.localToScene(radialSlot.getBoundsInLocal()).getMinY())
            .isCloseTo(promptRow.localToScene(promptRow.getBoundsInLocal()).getMinY(), within(1.0));

        layout(controller, 800, 500);

        then(radial.diameter()).isCloseTo(radialSlot.getWidth(), within(1.0));
        then(radial.getWidth()).isCloseTo(radial.getHeight(), within(1.0));
    }

    @Test
    void radial_tracks_prompt_height_when_questions_pane_is_inserted_and_stays_clear() {
        MainAppController controller = loadController(null);
        layout(controller, 800, 800);

        QuestionsPane pane = new QuestionsPane();
        pane.questions.add(new Question(new ToolInvocationMessage(
            new InvocationJSONObject("AskQuestion", new JSONObject(Map.of(
                "question", "What should the application do?"
            )))
        )));

        interact(() -> {
            controller.human(pane);
            layoutNow(controller, 800, 800);
        });

        TextArea prompt = prompt(controller);
        RadialMenu radial = radialMenu(controller);

        then(prompt.getHeight()).isEqualTo(75);
        then(radial.diameter()).isCloseTo(125.0, within(1.0));
        then(radial.getWidth()).isCloseTo(radial.getHeight(), within(1.0));

        Bounds radialBounds = radial.localToScene(radial.getBoundsInLocal());
        GUIRenderer conversation = (GUIRenderer) controller.getRoot().lookup("#conversation");
        Bounds conversationBounds = conversation.localToScene(conversation.getBoundsInLocal());

        then(conversationBounds.getMaxY()).isLessThanOrEqualTo(radialBounds.getMinY());
    }

    private RadialMenu radialMenu(MainAppController controller) {
        return (RadialMenu) controller.getRoot().lookup("#radialMenu");
    }

    private Label hub(MainAppController controller) {
        return controller.radialHub();
    }

    private TextArea prompt(MainAppController controller) {
        HBox promptRow = (HBox) controller.getRoot().lookup("#promptRow");
        return (TextArea) promptRow.getChildren().get(1);
    }

    private void fireWedge(MainAppController controller, int index) {
        RadialMenu radial = radialMenu(controller);
        Node wedge = radial.getChildren().get(index);
        interact(() -> wedge.fireEvent(new MouseEvent(
            MouseEvent.MOUSE_CLICKED, 1, 1, 1, 1, MouseButton.PRIMARY, 1,
            false, false, false, false, true, false, false, true, false, false, null
        )));
    }

    private boolean segmentIsSelected(MainAppController controller, int index) {
        Node wedge = radialMenu(controller).getChildren().get(index);
        return wedge.getPseudoClassStates().contains(javafx.css.PseudoClass.getPseudoClass("selected"));
    }

    private boolean radialHasNoHighlight(MainAppController controller) {
        RadialMenu radial = radialMenu(controller);
        return radial.getChildren().stream()
            .noneMatch(node -> node.getPseudoClassStates()
                .contains(javafx.css.PseudoClass.getPseudoClass("selected")));
    }

    private void layout(MainAppController controller, double width, double height) {
        interact(() -> layoutNow(controller, width, height));
        WaitForAsyncUtils.waitForFxEvents();
    }

    private void layoutNow(MainAppController controller, double width, double height) {
        Parent root = (Parent) controller.getRoot();
        if (root.getScene() == null) {
            Scene scene = ste.ai.viber.test.FXTestSupport.styled(new Scene(root, width, height));
            stage.setScene(scene);
            stage.show();
        } else {
            stage.setWidth(width);
            stage.setHeight(height);
        }
        ((Region) root).resize(width, height);
        root.applyCss();
        root.layout();
    }

    private javafx.scene.control.MenuItem getActorMenuItem(MainAppController controller, int index) {
        MenuBar menuBar = (MenuBar) controller.getRoot().lookup(".menu-bar");
        Menu actorMenu = menuBar.getMenus().stream()
            .filter(m -> "Actor".equals(m.getText()))
            .findFirst()
            .orElseThrow();
        return actorMenu.getItems().get(index);
    }

    private ConversationManager conversationManager(MainAppController controller) throws Exception {
        java.lang.reflect.Field field = MainAppController.class.getDeclaredField("conversationManager");
        field.setAccessible(true);
        return (ConversationManager) field.get(controller);
    }

    private boolean prepareAgentForChat(MainAppController controller, Chat chat) throws Exception {
        java.lang.reflect.Method method = MainAppController.class.getDeclaredMethod("prepareAgentForChat", Chat.class);
        method.setAccessible(true);
        return (boolean) method.invoke(controller, chat);
    }

    private Actor currentActor(MainAppController controller) throws Exception {
        java.lang.reflect.Field field = MainAppController.class.getDeclaredField("currentActor");
        field.setAccessible(true);
        return (Actor) field.get(controller);
    }

    private Button forgetButton(GUIRenderer renderer, int index) {
        interact(() -> {
            if (renderer.getScene() == null) {
                javafx.scene.Parent top = renderer;
                while (top.getParent() != null) {
                    top = top.getParent();
                }
                ste.ai.viber.test.FXTestSupport.styled(new Scene(top, 700, 500));
                top.applyCss();
                top.layout();
            }
        });
        return (Button) renderer.lookupAll("#forget").toArray()[index];
    }

    private DialogPane awaitDialogWithContent(String content) throws Exception {
        AtomicReference<DialogPane> found = new AtomicReference<>();
        WaitForAsyncUtils.waitFor(5, TimeUnit.SECONDS, () -> {
            try {
                found.set(dialogPaneWithContent(content));
                return true;
            } catch (NoSuchElementException e) {
                return false;
            }
        });
        return found.get();
    }

    private void awaitServersShown(DialogPane dialog) throws Exception {
        WaitForAsyncUtils.waitFor(5, TimeUnit.SECONDS, () -> !dialog.lookup("#mcpServerChoices").isDisabled());
        WaitForAsyncUtils.waitForFxEvents();
    }

    private DialogPane dialogPaneWithContent(String content) {
        return Window.getWindows().stream()
            .filter(Window::isShowing)
            .filter(window -> window.getScene() != null)
            .flatMap(window -> {
                Node root = window.getScene().getRoot();
                if (root instanceof DialogPane dialogPane) {
                    return Stream.of(dialogPane);
                }
                return Stream.ofNullable(root.lookup(".dialog-pane"))
                    .filter(DialogPane.class::isInstance)
                    .map(DialogPane.class::cast);
            })
            .filter(dialog -> {
                if (dialog.getContentText() != null && dialog.getContentText().contains(content)) {
                    return true;
                }
                if (dialog.getHeaderText() != null && dialog.getHeaderText().contains(content)) {
                    return true;
                }
                Node contentNode = dialog.getContent();
                if (contentNode != null) {
                    return findLabels(contentNode).stream()
                        .map(Label::getText)
                        .anyMatch(text -> text.contains(content));
                }
                return false;
            })
            .findFirst()
            .orElseThrow(() -> new NoSuchElementException("No DialogPane with content: " + content + " found among windows: " +
                Window.getWindows().stream().filter(Window::isShowing).count()));
    }

    private long visibleDialogCount() {
        return Window.getWindows().stream()
            .filter(Window::isShowing)
            .filter(window -> window.getScene() != null)
            .filter(window -> {
                Node root = window.getScene().getRoot();
                return root instanceof DialogPane || root.lookup(".dialog-pane") instanceof DialogPane;
            })
            .count();
    }

    private List<Label> findLabels(Node node) {
        List<Label> labels = new ArrayList<>();
        if (node instanceof Label label) {
            labels.add(label);
        }
        if (node instanceof javafx.scene.Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                labels.addAll(findLabels(child));
            }
        }
        return labels;
    }

    private Button dialogButton(DialogPane dialogPane, String text) {
        return dialogPane.getButtonTypes().stream()
            .filter(buttonType -> buttonType.getText().equals(text))
            .map(dialogPane::lookupButton)
            .map(Button.class::cast)
            .findFirst()
            .orElseThrow();
    }

    @Test
    void status_line_is_at_the_bottom_of_the_window_below_the_split_pane() {
        MainAppController controller = loadController(null);
        VBox root = (VBox) controller.getRoot();
        HBox statusLine = (HBox) root.lookup("#statusLine");
        Label workingDirectory = (Label) root.lookup("#workingDirectory");
        Label mcpStatus = (Label) root.lookup("#mcpConnectionStatus");
        Button reconnect = (Button) root.lookup("#mcpReconnectButton");

        interact(() -> {
            stage.setScene(new Scene(root, 700, 500));
            stage.show();
            root.applyCss();
            root.layout();
        });

        then(root.getChildren().get(1)).isInstanceOf(SplitPane.class);
        then(root.getChildren().getLast()).isSameAs(statusLine);
        then(statusLine.getBoundsInParent().getMinY()).isGreaterThanOrEqualTo(root.getChildren().get(1).getBoundsInParent().getMaxY());
        then(statusLine.getBoundsInParent().getMaxY()).isCloseTo(root.getHeight(), within(1.0));
        then(statusLine.getWidth()).isCloseTo(root.getWidth(), within(1.0));
        then(mcpStatus.getBoundsInParent().getMinX()).isGreaterThan(workingDirectory.getBoundsInParent().getMinX());
        then(reconnect.getBoundsInParent().getMaxX()).isCloseTo(statusLine.getWidth() - 10.0, within(2.0));
    }

    @Test
    void status_line_shows_mcp_disconnected_when_no_server_is_connected() {
        MainAppController controller = loadController(null);

        Label mcpStatus = (Label) controller.getRoot().lookup("#mcpConnectionStatus");

        then(mcpStatus.getText()).isEqualTo("MCP: None");
    }

    @Test
    void disconnected_status_shows_an_accessible_reconnect_icon_button() {
        MainAppController controller = loadController(null);

        Button reconnect = (Button) controller.getRoot().lookup("#mcpReconnectButton");

        then(reconnect.isVisible()).isTrue();
        then(reconnect.isManaged()).isTrue();
        then(reconnect.getGraphic()).isNotNull();
        then(reconnect.getAccessibleText()).isEqualTo("Reconnect to MCP server");
        then(reconnect.getTooltip().getText()).isEqualTo("Reconnect to MCP server");
    }

    @Test
    void reconnect_dialog_connects_to_an_entered_url_and_shows_it_in_the_status_line() throws Exception {
        MainAppController controller = loadController(null);
        AtomicInteger discoveries = new AtomicInteger();
        List<URI> connected = new java.util.concurrent.CopyOnWriteArrayList<>();
        CountDownLatch registered = new CountDownLatch(1);

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            controller.mcpStartup(new McpStartup(executor, () -> {
                discoveries.incrementAndGet();
                return List.of();
            }, selected -> testMcpSession(), () -> Path.of("/work/acme"), url -> {
                connected.add(url);
                return testMcpSession(true, null, new AtomicBoolean(), request -> ToolProviderResult.builder().build(), registered);
            }));

            interact(((Button) controller.getRoot().lookup("#mcpReconnectButton"))::fire);
            DialogPane dialog = awaitDialogWithContent(McpServerDialog.NO_SERVERS_TEXT);
            interact(() -> ((javafx.scene.control.TextField) dialog.lookup("#mcpUrlField")).setText("http://example.org:9000/mcp"));
            interact(() -> ((Button) dialog.lookupButton(ButtonType.OK)).fire());
            then(registered.await(2, TimeUnit.SECONDS)).isTrue();
            WaitForAsyncUtils.waitForFxEvents();

            then(connected).containsExactly(URI.create("http://example.org:9000/mcp"));
            then(((Label) controller.getRoot().lookup("#mcpConnectionStatus")).getText()).isEqualTo("MCP: http://example.org:9000/mcp");
            interact(controller::closeMcpSession);
        }
    }

    @Test
    void reconnect_dialog_shows_an_error_and_stays_disconnected_when_the_entered_url_cannot_be_reached() throws Exception {
        MainAppController controller = loadController(null);

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            controller.mcpStartup(new McpStartup(executor, List::of, selected -> testMcpSession(), () -> Path.of("/work/acme"), url -> {
                throw new IllegalStateException("connection refused");
            }));

            interact(((Button) controller.getRoot().lookup("#mcpReconnectButton"))::fire);
            DialogPane dialog = awaitDialogWithContent(McpServerDialog.NO_SERVERS_TEXT);
            interact(() -> ((javafx.scene.control.TextField) dialog.lookup("#mcpUrlField")).setText("http://localhost:1/mcp"));
            interact(() -> ((Button) dialog.lookupButton(ButtonType.OK)).fire());

            DialogPane error = awaitDialogWithContent("Could not connect to MCP server http://localhost:1/mcp");
            then(((Label) controller.getRoot().lookup("#mcpConnectionStatus")).getText()).isEqualTo("MCP: None");
            interact(() -> ((Button) error.lookupButton(ButtonType.OK)).fire());
        }
    }

    @Test
    void reconnect_icon_is_small() {
        MainAppController controller = loadController(null);

        Button reconnect = (Button) controller.getRoot().lookup("#mcpReconnectButton");

        then(((org.kordamp.ikonli.javafx.FontIcon) reconnect.getGraphic()).getIconSize()).isLessThan(12);
    }

    @Test
    void reconnect_while_connected_asks_for_confirmation_and_cancel_keeps_the_session() throws Exception {
        MainAppController controller = loadController(null);
        DiscoveredServer server = new DiscoveredServer("Uzzo", "127.0.0.1", 8990, "/mcp", "");
        CountDownLatch registered = new CountDownLatch(1);
        AtomicBoolean sessionClosed = new AtomicBoolean();
        AtomicInteger discoveries = new AtomicInteger();

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            controller.mcpStartup(new McpStartup(executor, () -> {
                discoveries.incrementAndGet();
                return List.of(server);
            }, selected -> testMcpSession(true, null, sessionClosed, request -> ToolProviderResult.builder().build(), registered)));
            interact(controller::discoverMcpServers);
            then(registered.await(2, TimeUnit.SECONDS)).isTrue();
            WaitForAsyncUtils.waitForFxEvents();

            interact(((Button) controller.getRoot().lookup("#mcpReconnectButton"))::fire);
            DialogPane confirm = awaitDialogWithContent("already connected");
            interact(() -> ((Button) confirm.lookupButton(ButtonType.CANCEL)).fire());
            WaitForAsyncUtils.waitForFxEvents();

            then(discoveries.get()).isEqualTo(1);
            then(sessionClosed.get()).isFalse();
            then(((Label) controller.getRoot().lookup("#mcpConnectionStatus")).getText()).isEqualTo("MCP: Uzzo");

            interact(controller::closeMcpSession);
        }
    }

    @Test
    void reconnect_when_not_connected_does_not_ask_for_confirmation() throws Exception {
        MainAppController controller = loadController(null);
        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            controller.mcpStartup(new McpStartup(executor, List::of, selected -> {
                throw new AssertionError("not expected");
            }));

            interact(((Button) controller.getRoot().lookup("#mcpReconnectButton"))::fire);
            DialogPane dialog = awaitDialogWithContent(McpServerDialog.HEADER_TEXT);

            then(dialog).isNotNull();
            interact(() -> ((Button) dialog.lookupButton(ButtonType.CANCEL)).fire());
            WaitForAsyncUtils.waitForFxEvents();
        }
    }

    @Test
    void reconnect_icon_spins_while_connecting_and_stops_when_settled() throws Exception {
        MainAppController controller = loadController(null);
        DiscoveredServer server = new DiscoveredServer("Uzzo", "127.0.0.1", 8990, "/mcp", "");
        CountDownLatch release = new CountDownLatch(1);
        CountDownLatch registered = new CountDownLatch(1);
        Button reconnect = (Button) controller.getRoot().lookup("#mcpReconnectButton");

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            controller.mcpStartup(new McpStartup(executor, () -> {
                try {
                    release.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                return List.of(server);
            }, selected -> testMcpSession(true, null, new AtomicBoolean(), request -> ToolProviderResult.builder().build(), registered)));

            interact(controller::discoverMcpServers);
            WaitForAsyncUtils.waitForFxEvents();
            then(reconnect.getStyleClass()).contains(MainAppController.MCP_CONNECTING_STYLE);
            WaitForAsyncUtils.waitFor(2, TimeUnit.SECONDS, () -> reconnect.getGraphic().getRotate() != 0);

            release.countDown();
            then(registered.await(2, TimeUnit.SECONDS)).isTrue();
            WaitForAsyncUtils.waitForFxEvents();

            then(reconnect.getStyleClass()).doesNotContain(MainAppController.MCP_CONNECTING_STYLE);
            then(reconnect.getGraphic().getRotate()).isZero();
            interact(controller::closeMcpSession);
        }
    }

    @Test
    void status_line_tracks_mcp_connection_and_session_close() throws Exception {
        MainAppController controller = loadController(null);
        DiscoveredServer server = new DiscoveredServer("Uzzo", "127.0.0.1", 8990, "/mcp", "");
        CountDownLatch registered = new CountDownLatch(1);
        AtomicBoolean sessionClosed = new AtomicBoolean();
        Label mcpStatus = (Label) controller.getRoot().lookup("#mcpConnectionStatus");
        Button reconnect = (Button) controller.getRoot().lookup("#mcpReconnectButton");

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            controller.mcpStartup(new McpStartup(executor, () -> List.of(server), selected ->
                testMcpSession(true, null, sessionClosed, request -> ToolProviderResult.builder().build(), registered)
            ));

            interact(controller::discoverMcpServers);
            then(registered.await(2, TimeUnit.SECONDS)).isTrue();
            WaitForAsyncUtils.waitForFxEvents();

            then(mcpStatus.getText()).isEqualTo("MCP: Uzzo");
            then(reconnect.isVisible()).isTrue();
            then(reconnect.isManaged()).isTrue();

            interact(controller::closeMcpSession);

            then(mcpStatus.getText()).isEqualTo("MCP: None");
            then(reconnect.isVisible()).isTrue();
            then(reconnect.isManaged()).isTrue();
        }

        then(sessionClosed.get()).isTrue();
    }

    @Test
    void startup_with_mcp_url_connects_to_it_without_discovery() throws Exception {
        CLIOptions options = new CLIOptions();
        options.mcp(URI.create("http://localhost:8990/mcp"));
        MainAppController controller = loadController(options);
        AtomicInteger discoveries = new AtomicInteger();
        AtomicReference<URI> connectedUrl = new AtomicReference<>();
        CountDownLatch registered = new CountDownLatch(1);

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            controller.mcpStartup(new McpStartup(executor, () -> {
                discoveries.incrementAndGet();
                return List.of();
            }, selected -> testMcpSession(), () -> Path.of("/work/acme"), url -> {
                connectedUrl.set(url);
                return testMcpSession(true, null, new AtomicBoolean(), request -> ToolProviderResult.builder().build(), registered);
            }));

            interact(controller::startMcp);
            then(registered.await(2, TimeUnit.SECONDS)).isTrue();
            WaitForAsyncUtils.waitForFxEvents();

            then(connectedUrl.get()).isEqualTo(URI.create("http://localhost:8990/mcp"));
            then(discoveries.get()).isZero();
            then(((Label) controller.getRoot().lookup("#mcpConnectionStatus")).getText())
                .isEqualTo("MCP: http://localhost:8990/mcp");
            interact(controller::closeMcpSession);
        }
    }

    @Test
    void startup_without_mcp_url_runs_discovery() throws Exception {
        MainAppController controller = loadController(null);
        CountDownLatch discovered = new CountDownLatch(1);
        AtomicBoolean urlConnectionAttempted = new AtomicBoolean();

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            controller.mcpStartup(new McpStartup(executor, () -> {
                discovered.countDown();
                return List.of();
            }, selected -> testMcpSession(), () -> Path.of("/work/acme"), url -> {
                urlConnectionAttempted.set(true);
                return testMcpSession();
            }));

            interact(controller::startMcp);
            then(discovered.await(2, TimeUnit.SECONDS)).isTrue();
            WaitForAsyncUtils.waitForFxEvents();
        }

        then(urlConnectionAttempted.get()).isFalse();
    }

    @Test
    void startup_reports_an_unreachable_mcp_url_and_stays_disconnected() throws Exception {
        CLIOptions options = new CLIOptions();
        options.mcp(URI.create("http://localhost:8990/mcp"));
        MainAppController controller = loadController(options);
        AtomicInteger discoveries = new AtomicInteger();

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            controller.mcpStartup(new McpStartup(executor, () -> {
                discoveries.incrementAndGet();
                return List.of();
            }, selected -> testMcpSession(), () -> Path.of("/work/acme"), url -> {
                throw new IllegalStateException("connection refused");
            }));

            interact(controller::startMcp);
            AtomicReference<DialogPane> error = new AtomicReference<>();
            WaitForAsyncUtils.waitFor(5, TimeUnit.SECONDS, () -> {
                try {
                    error.set(dialogPaneWithContent("Could not connect to MCP server http://localhost:8990/mcp: connection refused"));
                    return true;
                } catch (NoSuchElementException e) {
                    return false;
                }
            });

            then(discoveries.get()).isZero();
            then(((Label) controller.getRoot().lookup("#mcpConnectionStatus")).getText()).isEqualTo("MCP: None");
            Button reconnect = (Button) controller.getRoot().lookup("#mcpReconnectButton");
            then(reconnect.isVisible()).isTrue();
            then(reconnect.getStyleClass()).doesNotContain(MainAppController.MCP_CONNECTING_STYLE);
            interact(() -> ((Button) error.get().lookupButton(ButtonType.OK)).fire());
        }
    }

    @Test
    void reconnect_after_startup_with_mcp_url_offers_that_url_and_still_runs_discovery() throws Exception {
        CLIOptions options = new CLIOptions();
        options.mcp(URI.create("http://localhost:8990/mcp"));
        MainAppController controller = loadController(options);
        CountDownLatch discovered = new CountDownLatch(1);
        AtomicInteger urlConnections = new AtomicInteger();

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            controller.mcpStartup(new McpStartup(executor, () -> {
                discovered.countDown();
                return List.of();
            }, selected -> testMcpSession(), () -> Path.of("/work/acme"), url -> {
                urlConnections.incrementAndGet();
                return testMcpSession();
            }));

            interact(controller::startMcp);
            WaitForAsyncUtils.waitFor(5, TimeUnit.SECONDS, () -> urlConnections.get() == 1);
            WaitForAsyncUtils.waitForFxEvents();

            interact(controller::reconnectMcpServer);
            DialogPane confirm = awaitDialogWithContent("already connected");
            interact(() -> ((Button) confirm.lookupButton(ButtonType.OK)).fire());
            then(discovered.await(2, TimeUnit.SECONDS)).isTrue();
            DialogPane noServers = awaitDialogWithContent(McpServerDialog.NO_SERVERS_TEXT);
            then(((javafx.scene.control.RadioButton) noServers.lookup("#mcpSourceUrl")).isSelected()).isTrue();
            then(((javafx.scene.control.TextField) noServers.lookup("#mcpUrlField")).getText()).isEqualTo("http://localhost:8990/mcp");
            interact(() -> ((Button) noServers.lookupButton(ButtonType.CANCEL)).fire());
            WaitForAsyncUtils.waitForFxEvents();
        }

        then(urlConnections.get()).isEqualTo(1);
        then(((Label) controller.getRoot().lookup("#mcpConnectionStatus")).getText()).isEqualTo("MCP: None");
    }

    @Test
    void application_exit_ends_the_active_mcp_session() throws Exception {
        MainAppController controller = loadController(null);
        DiscoveredServer server = new DiscoveredServer("Uzzo", "127.0.0.1", 8990, "/mcp", "");
        CountDownLatch registered = new CountDownLatch(1);
        AtomicBoolean sessionClosed = new AtomicBoolean();
        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            controller.mcpStartup(new McpStartup(executor, () -> List.of(server), selected ->
                testMcpSession(true, null, sessionClosed, request -> ToolProviderResult.builder().build(), registered)
            ));

            interact(controller::discoverMcpServers);
            then(registered.await(2, TimeUnit.SECONDS)).isTrue();
            WaitForAsyncUtils.waitForFxEvents();

            ViberApplication application = new ViberApplication();
            java.lang.reflect.Field controllerField = ViberApplication.class.getDeclaredField("mainAppController");
            controllerField.setAccessible(true);
            controllerField.set(application, controller);

            interact(application::stop);

            then(sessionClosed.get()).isTrue();
            then(((Label) controller.getRoot().lookup("#mcpConnectionStatus")).getText()).isEqualTo("MCP: None");
        }
    }

    @Test
    void application_exit_without_an_mcp_session_does_not_show_a_close_error() throws Exception {
        MainAppController controller = loadController(null);
        ViberApplication application = new ViberApplication();
        java.lang.reflect.Field controllerField = ViberApplication.class.getDeclaredField("mainAppController");
        controllerField.setAccessible(true);
        controllerField.set(application, controller);
        long openDialogs = visibleDialogCount();

        interact(application::stop);


        then(visibleDialogCount()).isEqualTo(openDialogs);
        then(((Label) controller.getRoot().lookup("#mcpConnectionStatus")).getText()).isEqualTo("MCP: None");
    }

    @Test
    void reconnect_button_leaves_the_app_disconnected_when_discovery_finds_no_server() throws Exception {
        MainAppController controller = loadController(null);
        CountDownLatch discoveryFinished = new CountDownLatch(1);
        AtomicBoolean connectionAttempted = new AtomicBoolean();
        Button reconnect = (Button) controller.getRoot().lookup("#mcpReconnectButton");
        WaitForAsyncUtils.waitForFxEvents();
        List<ChatCanvas.ChatColumn> existingColumns = List.copyOf(controller.conversation.chats());

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            controller.mcpStartup(new McpStartup(executor, () -> {
                discoveryFinished.countDown();
                return List.of();
            }, selected -> {
                connectionAttempted.set(true);
                return testMcpSession();
            }));

            interact(reconnect::fire);
            then(discoveryFinished.await(2, TimeUnit.SECONDS)).isTrue();
            DialogPane noServers = awaitDialogWithContent(McpServerDialog.NO_SERVERS_TEXT);
            then(noServers.lookupButton(ButtonType.OK).isDisabled()).isTrue();
            interact(() -> ((Button) noServers.lookupButton(ButtonType.CANCEL)).fire());
            WaitForAsyncUtils.waitForFxEvents();

            then(connectionAttempted.get()).isFalse();
            then(((Label) controller.getRoot().lookup("#mcpConnectionStatus")).getText()).isEqualTo("MCP: None");
            then(reconnect.isVisible()).isTrue();
            then(controller.conversation.chats()).containsExactlyElementsOf(existingColumns);
        }
    }

    @Test
    void reconnect_button_is_disabled_until_server_selection_dialog_closes() throws Exception {
        MainAppController controller = loadController(null);
        List<DiscoveredServer> servers = List.of(
            new DiscoveredServer("Uzzo A", "127.0.0.1", 8990, "/mcp", ""),
            new DiscoveredServer("Uzzo B", "127.0.0.1", 8991, "/mcp", "")
        );
        AtomicInteger discoveries = new AtomicInteger();
        AtomicBoolean connectionAttempted = new AtomicBoolean();
        Button reconnect = (Button) controller.getRoot().lookup("#mcpReconnectButton");

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            controller.mcpStartup(new McpStartup(executor, () -> {
                discoveries.incrementAndGet();
                return servers;
            }, selected -> {
                connectionAttempted.set(true);
                return testMcpSession();
            }));

            interact(() -> {
                reconnect.fire();
                reconnect.fire();
            });

            AtomicReference<DialogPane> choice = new AtomicReference<>();
            WaitForAsyncUtils.waitFor(5, TimeUnit.SECONDS, () -> {
                try {
                    choice.set(dialogPaneWithContent(McpServerDialog.HEADER_TEXT));
                    return true;
                } catch (NoSuchElementException e) {
                    return false;
                }
            });
            awaitServersShown(choice.get());
            then(reconnect.getStyleClass()).contains(MainAppController.MCP_CONNECTING_STYLE);
            then(discoveries.get()).isEqualTo(1);

            interact(() -> ((Button) choice.get().lookupButton(ButtonType.CANCEL)).fire());
            WaitForAsyncUtils.waitForFxEvents();

            then(reconnect.getStyleClass()).doesNotContain(MainAppController.MCP_CONNECTING_STYLE);
            then(reconnect.getGraphic().getRotate()).isZero();
            then(connectionAttempted.get()).isFalse();
        }
    }

    @Test
    void reconnect_opens_the_server_dialog_with_progress_before_discovery_finishes() throws Exception {
        MainAppController controller = loadController(null);
        DiscoveredServer server = new DiscoveredServer("Uzzo", "127.0.0.1", 8990, "/mcp", "");
        CountDownLatch releaseDiscovery = new CountDownLatch(1);
        AtomicBoolean connectionAttempted = new AtomicBoolean();

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            controller.mcpStartup(new McpStartup(executor, () -> {
                try {
                    releaseDiscovery.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                return List.of(server);
            }, selected -> {
                connectionAttempted.set(true);
                return testMcpSession();
            }));

            interact(controller::reconnectMcpServer);
            DialogPane dialog = awaitDialogWithContent(McpServerDialog.SEARCHING_TEXT);

            then(dialog.lookup("#mcpDiscoveryProgress").isVisible()).isTrue();
            then(dialog.lookup("#mcpServerChoices").isDisabled()).isTrue();
            then(dialog.lookupButton(ButtonType.OK).isDisabled()).isTrue();

            releaseDiscovery.countDown();
            awaitServersShown(dialog);

            then(dialog.lookup("#mcpDiscoveryProgress").isVisible()).isFalse();
            then(((ComboBox<?>) dialog.lookup("#mcpServerChoices")).getValue()).isEqualTo(server);
            then(dialog.lookupButton(ButtonType.OK).isDisabled()).isFalse();

            interact(() -> ((Button) dialog.lookupButton(ButtonType.CANCEL)).fire());
            WaitForAsyncUtils.waitForFxEvents();
        }

        then(connectionAttempted.get()).isFalse();
    }

    @Test
    void reconnect_button_runs_discovery_and_registers_a_discovered_server() throws Exception {
        MainAppController controller = loadController(null);
        DiscoveredServer server = new DiscoveredServer("Uzzo", "127.0.0.1", 8990, "/mcp", "");
        CountDownLatch registered = new CountDownLatch(1);
        Button reconnect = (Button) controller.getRoot().lookup("#mcpReconnectButton");

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            controller.mcpStartup(new McpStartup(executor, () -> List.of(server), selected ->
                testMcpSession(true, null, new AtomicBoolean(), request -> ToolProviderResult.builder().build(), registered)
            ));

            interact(reconnect::fire);
            DialogPane choice = awaitDialogWithContent(McpServerDialog.HEADER_TEXT);
            awaitServersShown(choice);
            interact(() -> ((Button) choice.lookupButton(ButtonType.OK)).fire());
            then(registered.await(2, TimeUnit.SECONDS)).isTrue();
            WaitForAsyncUtils.waitForFxEvents();

            then(((Label) controller.getRoot().lookup("#mcpConnectionStatus")).getText()).isEqualTo("MCP: Uzzo");
            then(reconnect.isVisible()).isTrue();
            interact(controller::closeMcpSession);
        }
    }

    @Test
    void reconnect_closes_the_old_session_before_discovery_and_preserves_open_conversations() throws Exception {
        MainAppController controller = loadController(null);
        DiscoveredServer server = new DiscoveredServer("Uzzo", "127.0.0.1", 8990, "/mcp", "");
        CountDownLatch firstRegistered = new CountDownLatch(1);
        CountDownLatch secondRegistered = new CountDownLatch(1);
        AtomicBoolean firstSessionClosed = new AtomicBoolean();
        AtomicBoolean reconnectDiscoverySawClosedSession = new AtomicBoolean();
        AtomicInteger discoveries = new AtomicInteger();
        AtomicInteger connections = new AtomicInteger();
        ToolProvider emptyTools = request -> ToolProviderResult.builder().build();

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            controller.mcpStartup(new McpStartup(executor, () -> {
                if (discoveries.incrementAndGet() == 2) {
                    reconnectDiscoverySawClosedSession.set(firstSessionClosed.get());
                }
                return List.of(server);
            }, selected -> {
                if (connections.incrementAndGet() == 1) {
                    return testMcpSession(true, null, firstSessionClosed, emptyTools, firstRegistered);
                }
                return testMcpSession(true, null, new AtomicBoolean(), emptyTools, secondRegistered);
            }));

            interact(controller::discoverMcpServers);
            then(firstRegistered.await(2, TimeUnit.SECONDS)).isTrue();
            WaitForAsyncUtils.waitForFxEvents();
            List<ChatCanvas.ChatColumn> existingColumns = List.copyOf(controller.conversation.chats());

            interact(controller::reconnectMcpServer);
            DialogPane confirm = awaitDialogWithContent("already connected");
            interact(() -> ((Button) confirm.lookupButton(ButtonType.OK)).fire());
            DialogPane choice = awaitDialogWithContent(McpServerDialog.HEADER_TEXT);
            awaitServersShown(choice);
            interact(() -> ((Button) choice.lookupButton(ButtonType.OK)).fire());
            then(secondRegistered.await(2, TimeUnit.SECONDS)).isTrue();
            WaitForAsyncUtils.waitForFxEvents();

            then(discoveries.get()).isEqualTo(2);
            then(connections.get()).isEqualTo(2);
            then(firstSessionClosed.get()).isTrue();
            then(reconnectDiscoverySawClosedSession.get()).isTrue();
            then(controller.conversation.chats()).containsExactlyElementsOf(existingColumns);
            then(((Label) controller.getRoot().lookup("#mcpConnectionStatus")).getText()).isEqualTo("MCP: Uzzo");
            then(((Button) controller.getRoot().lookup("#mcpReconnectButton")).isVisible()).isTrue();

            interact(controller::closeMcpSession);
        }
    }

    @Test
    void lost_mcp_server_is_reported_and_prompts_do_not_fall_back() throws Exception {
        MainAppController controller = loadController(null);
        DiscoveredServer server = new DiscoveredServer("Uzzo", "127.0.0.1", 8990, "/mcp", "");
        CountDownLatch registered = new CountDownLatch(1);
        CountDownLatch reconnected = new CountDownLatch(1);
        AtomicInteger discoveries = new AtomicInteger();
        AtomicInteger connections = new AtomicInteger();
        ToolProvider unavailableTools = request -> {
            throw new ServerUnavailableException("The server stopped");
        };
        ToolProvider availableTools = request -> ToolProviderResult.builder().build();

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            controller.mcpStartup(new McpStartup(executor, () -> {
                discoveries.incrementAndGet();
                return List.of(server);
            }, selected -> {
                if (connections.incrementAndGet() == 1) {
                    return testMcpSession(true, null, new AtomicBoolean(), unavailableTools, registered);
                }
                return testMcpSession(true, null, new AtomicBoolean(), availableTools, reconnected);
            }));

            interact(controller::discoverMcpServers);
            then(registered.await(2, TimeUnit.SECONDS)).isTrue();
            WaitForAsyncUtils.waitForFxEvents();

            java.lang.reflect.Field providerField = MainAppController.class.getDeclaredField("mcpToolProvider");
            providerField.setAccessible(true);
            ToolProvider provider = (ToolProvider) providerField.get(controller);
            Throwable failure = null;
            try {
                provider.provideTools(new dev.langchain4j.service.tool.ToolProviderRequest(
                    null, dev.langchain4j.data.message.UserMessage.from("search")
                ));
            } catch (RuntimeException e) {
                failure = e;
            }
            then(failure).isInstanceOf(ServerUnavailableException.class);
            WaitForAsyncUtils.waitForFxEvents();

            then(((Label) controller.getRoot().lookup("#mcpConnectionStatus")).getText()).isEqualTo("MCP: None");
            then(((Button) controller.getRoot().lookup("#mcpReconnectButton")).isVisible()).isTrue();
            DialogPane lossAlert = dialogPaneWithContent("MCP server connection was lost");
            interact(() -> ((Button) lossAlert.lookupButton(ButtonType.OK)).fire());

            AtomicInteger promptCalls = new AtomicInteger();
            Actor actor = new Actor() {
                @Override
                public Conversation conversation() {
                    return new Conversation();
                }

                @Override
                public void chat(Chat chat, java.util.function.Consumer<ste.llm.chat.model.ChatMessage> onMessage) {
                    promptCalls.incrementAndGet();
                }
            };
            java.lang.reflect.Field actorField = MainAppController.class.getDeclaredField("currentActor");
            actorField.setAccessible(true);
            actorField.set(controller, actor);
            java.lang.reflect.Method send = MainAppController.class.getDeclaredMethod("handleSend");
            send.setAccessible(true);
            interact(() -> {
                controller.prompt.setText("use the project tools");
                try {
                    send.invoke(controller);
                } catch (ReflectiveOperationException e) {
                    throw new RuntimeException(e);
                }
            });
            WaitForAsyncUtils.waitForFxEvents();

            then(promptCalls.get()).isZero();
            then(controller.conversation.selectedChat().messages())
                .anySatisfy(message -> then(message).isInstanceOf(ErrorMessage.class));
            then(discoveries.get()).isEqualTo(1);

            interact(((Button) controller.getRoot().lookup("#mcpReconnectButton"))::fire);
            DialogPane choice = awaitDialogWithContent(McpServerDialog.HEADER_TEXT);
            awaitServersShown(choice);
            interact(() -> ((Button) choice.lookupButton(ButtonType.OK)).fire());
            then(reconnected.await(2, TimeUnit.SECONDS)).isTrue();
            WaitForAsyncUtils.waitForFxEvents();

            then(((Label) controller.getRoot().lookup("#mcpConnectionStatus")).getText()).isEqualTo("MCP: Uzzo");
            interact(() -> {
                controller.prompt.setText("retry after reconnect");
                try {
                    send.invoke(controller);
                } catch (ReflectiveOperationException e) {
                    throw new RuntimeException(e);
                }
            });
            WaitForAsyncUtils.waitForFxEvents();
            then(promptCalls.get()).isEqualTo(1);
            then(discoveries.get()).isEqualTo(2);
            interact(controller::closeMcpSession);
        }
    }

    @Test
    void status_line_has_a_thin_top_border() {
        MainAppController controller = loadController(null);
        VBox root = (VBox) controller.getRoot();
        HBox statusLine = (HBox) root.lookup("#statusLine");

        interact(() -> {
            stage.setScene(ste.ai.viber.test.FXTestSupport.styled(new Scene(root, 700, 500)));
            stage.show();
            root.applyCss();
            root.layout();
        });

        javafx.scene.layout.BorderWidths w = statusLine.getBorder().getStrokes().get(0).getWidths();
        then(w.getTop()).isEqualTo(1.0);
        then(w.getRight()).isZero();
        then(w.getBottom()).isZero();
        then(w.getLeft()).isZero();
    }

    @Test
    void status_line_shows_project_name_and_working_directory() throws Exception {
        MainAppController controller = loadController(null);
        Path dir = Files.createDirectories(tmp.resolve("work/acme"));
        Files.createDirectories(dir.resolve("uzz/project"));
        Files.writeString(dir.resolve("uzz/project/overview.md"), "# Viber\n");

        interact(() -> controller.statusLine(new ProjectInfo(dir)));

        Label name = (Label) controller.getRoot().lookup("#projectName");
        Label path = (Label) controller.getRoot().lookup("#workingDirectory");
        then(name.getText()).isEqualTo("Project: Viber");
        then(path.getText()).isEqualTo(dir.toAbsolutePath().toString());
    }

    @Test
    void status_line_shows_the_folder_name_when_overview_is_missing() throws Exception {
        MainAppController controller = loadController(null);
        Path dir = Files.createDirectories(tmp.resolve("work/acme"));

        interact(() -> controller.statusLine(new ProjectInfo(dir)));

        Label name = (Label) controller.getRoot().lookup("#projectName");
        then(name.getText()).isEqualTo("Project: acme");
    }

    @Test
    void status_line_is_filled_from_the_current_working_directory_at_startup() {
        MainAppController controller = loadController(null);
        ProjectInfo expected = new ProjectInfo(Path.of(System.getProperty("user.dir")));

        Label name = (Label) controller.getRoot().lookup("#projectName");
        Label path = (Label) controller.getRoot().lookup("#workingDirectory");
        then(name.getText()).isEqualTo("Project: " + expected.name());
        then(path.getText()).isEqualTo(expected.workingDirectory().toString());
    }

    @Test
    void status_line_shows_the_project_given_with_the_project_option() throws Exception {
        Path dir = Files.createDirectories(tmp.resolve("work/acme/uzz/project"));
        Files.writeString(dir.resolve("overview.md"), "# Acme\n");
        CLIOptions options = new CLIOptions();
        options.project(tmp.resolve("work/acme"));

        MainAppController controller = loadController(options);

        Label name = (Label) controller.getRoot().lookup("#projectName");
        Label path = (Label) controller.getRoot().lookup("#workingDirectory");
        then(name.getText()).isEqualTo("Project: Acme");
        then(path.getText()).isEqualTo(tmp.resolve("work/acme").toAbsolutePath().normalize().toString());
    }

    @Test
    void story_search_uses_the_stories_of_the_project() throws Exception {
        Path project = Files.createDirectories(tmp.resolve("work/empty"));
        CLIOptions options = new CLIOptions();
        options.project(project);
        MainAppController controller = loadController(options);

        then(controller.storiesRoot()).isEqualTo(project.toAbsolutePath().normalize().resolve("uzz/stories"));
    }

    @Test
    void mcp_registration_uses_the_project_directory() throws Exception {
        Path project = Files.createDirectories(tmp.resolve("work/acme"));
        CLIOptions options = new CLIOptions();
        options.project(project);

        MainAppController controller = loadController(options);

        then(controller.mcpStartup().baseDirectory()).isEqualTo(project.toAbsolutePath().normalize());
    }

    @Test
    void without_the_project_option_mcp_registration_uses_the_working_directory() {
        MainAppController controller = loadController(null);

        then(controller.mcpStartup().baseDirectory())
            .isEqualTo(Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize());
    }

    @Test
    void long_path_is_truncated_in_the_middle_with_the_full_path_in_a_tooltip() throws Exception {
        MainAppController controller = loadController(null);
        VBox root = (VBox) controller.getRoot();
        Path dir = Path.of("/very/long/working/directory/path/that/will/not/fit/in/the/status/line/of/the/window/project-acme");

        interact(() -> {
            controller.statusLine(new ProjectInfo(dir));
            stage.setScene(new Scene(root, 300, 400));
            stage.show();
            root.applyCss();
            root.layout();
        });

        Label path = (Label) root.lookup("#workingDirectory");
        javafx.scene.text.Text shown = (javafx.scene.text.Text) path.lookup(".text");
        then(shown.getText()).startsWith("/v").endsWith("project-acme").contains("...");
        then(shown.getText().length()).isLessThan(dir.toString().length());
        then(path.getTooltip().getText()).isEqualTo(dir.toString());
    }

    @Test
    void chat_tab_shows_the_ring_during_every_communication_with_the_actor() throws Exception {
        MainAppController controller = loadController(null);
        java.util.concurrent.atomic.AtomicReference<java.util.concurrent.CountDownLatch> gate =
            new java.util.concurrent.atomic.AtomicReference<>();
        ste.ai.viber.actor.Actor blocking = new ste.ai.viber.actor.Actor() {
            @Override
            public Conversation conversation() {
                return new Conversation();
            }

            @Override
            public void chat(Chat chat, java.util.function.Consumer<ste.llm.chat.model.ChatMessage> onMessage) {
                try {
                    gate.get().await();
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
            }
        };
        java.lang.reflect.Field actorField = MainAppController.class.getDeclaredField("currentActor");
        actorField.setAccessible(true);
        actorField.set(controller, blocking);
        java.lang.reflect.Method send = MainAppController.class.getDeclaredMethod("handleSend");
        send.setAccessible(true);

        for (int round = 0; round < 3; round++) {
            gate.set(new java.util.concurrent.CountDownLatch(1));
            final int n = round;
            interact(() -> {
                controller.prompt.setText("question " + n);
                try {
                    send.invoke(controller);
                } catch (ReflectiveOperationException e) {
                    throw new RuntimeException(e);
                }
            });
            WaitForAsyncUtils.waitForFxEvents();
            then(ring(controller)).as("round " + round).isTrue();

            gate.get().countDown();
            Thread.sleep(200);
            WaitForAsyncUtils.waitForFxEvents();
            then(ring(controller)).as("round " + round + " done").isFalse();
        }
    }

    @Test
    void escape_from_prompt_opens_undecorated_confirmation_and_never_mind_keeps_chat_running() throws Exception {
        MainAppController controller = loadController(null);
        CancellableTestActor actor = installCancellableActor(controller);
        showControllerOnStage(controller);
        startPrompt(controller, "question");

        then(actor.started.await(5, TimeUnit.SECONDS)).isTrue();
        interact(() -> controller.prompt.fireEvent(keyEvent(KeyCode.ESCAPE)));
        WaitForAsyncUtils.waitForFxEvents();

        DialogPane dialog = dialogPaneWithContent("Stop the current chat?");
        Stage dialogStage = (Stage) dialog.getScene().getWindow();
        then(dialogStage.getStyle()).isEqualTo(StageStyle.UNDECORATED);
        then(dialogStage.getModality()).isEqualTo(Modality.WINDOW_MODAL);
        then(dialogButton(dialog, "never mind")).isNotNull();
        then(dialogButton(dialog, "stop conversation").isDefaultButton()).isTrue();

        interact(() -> dialogButton(dialog, "never mind").fire());
        WaitForAsyncUtils.waitForFxEvents();

        then(actor.stopped.get()).isFalse();
        actor.finish();
    }

    @Test
    void escape_from_chat_confirms_stop_and_hides_only_its_activity_indicator() throws Exception {
        MainAppController controller = loadController(null);
        CancellableTestActor actor = installCancellableActor(controller);
        showControllerOnStage(controller);
        startPrompt(controller, "question");

        then(actor.started.await(5, TimeUnit.SECONDS)).isTrue();
        WaitForAsyncUtils.waitForFxEvents();
        then(ring(controller)).isTrue();

        interact(() -> controller.conversation.fireEvent(keyEvent(KeyCode.ESCAPE)));
        WaitForAsyncUtils.waitForFxEvents();
        DialogPane dialog = dialogPaneWithContent("Stop the current chat?");
        interact(() -> dialogButton(dialog, "stop conversation").fire());
        WaitForAsyncUtils.waitForFxEvents();

        then(actor.stopped.get()).isTrue();
        then(ring(controller)).isFalse();
    }

    @Test
    void escape_while_idle_does_not_open_a_dialog() throws Exception {
        MainAppController controller = loadController(null);
        showControllerOnStage(controller);

        interact(() -> controller.prompt.fireEvent(keyEvent(KeyCode.ESCAPE)));
        WaitForAsyncUtils.waitForFxEvents();

        then(hasOpenStopDialog()).isFalse();
    }

    @Test
    void escape_while_idle_after_completed_chat_does_not_open_a_dialog() throws Exception {
        MainAppController controller = loadController(null);
        CancellableTestActor actor = installCancellableActor(controller);
        showControllerOnStage(controller);
        startPrompt(controller, "question");

        then(actor.started.await(5, TimeUnit.SECONDS)).isTrue();
        actor.finish();
        Thread.sleep(100);
        WaitForAsyncUtils.waitForFxEvents();

        interact(() -> controller.prompt.fireEvent(keyEvent(KeyCode.ESCAPE)));
        WaitForAsyncUtils.waitForFxEvents();

        then(hasOpenStopDialog()).isFalse();
    }

    @Test
    void enter_in_stop_confirmation_dialog_stops_chat_and_closes_dialog() throws Exception {
        MainAppController controller = loadController(null);
        CancellableTestActor actor = installCancellableActor(controller);
        showControllerOnStage(controller);
        startPrompt(controller, "question");

        then(actor.started.await(5, TimeUnit.SECONDS)).isTrue();
        WaitForAsyncUtils.waitForFxEvents();

        interact(() -> controller.prompt.fireEvent(keyEvent(KeyCode.ESCAPE)));
        WaitForAsyncUtils.waitForFxEvents();

        DialogPane dialog = dialogPaneWithContent("Stop the current chat?");
        // Since "stop conversation" is now the default button, pressing ENTER should trigger it
        interact(() -> dialog.fireEvent(keyEvent(KeyCode.ENTER)));
        WaitForAsyncUtils.waitForFxEvents();

        then(actor.stopped.get()).isTrue();
        then(hasOpenStopDialog()).isFalse();
        then(ring(controller)).isFalse();
    }

    private Chat chatAt(MainAppController controller, int index) {
        final AtomicReference<Chat> chat = new AtomicReference<>();
        interact(() -> {
            controller.conversation.select(controller.conversation.chats().get(index));
            chat.set(controller.conversation.selectedChat());
        });
        return chat.get();
    }

    @Test
    void prompt_actions_are_shown_right_of_the_prompt_in_order_and_top_aligned() throws Exception {
        MainAppController controller = loadController(null);
        showControllerOnStage(controller);
        WaitForAsyncUtils.waitForFxEvents();

        VBox actions = (VBox) controller.getRoot().lookup("#promptActions");

        then(controller.promptRow.getChildren()).containsExactly(controller.radialSlot.getParent(), controller.prompt, actions);
        then(actions.getChildren()).extracting(node -> ((Button) node).getText())
            .containsExactly("Send", "Summarize", "Summarize in a new Chat", "New Chat");
        then(actions.getChildren()).extracting(Node::getId)
            .containsExactly("sendButton", "summarizeButton", "summarizeInNewChatButton", "newChatButton");
        then(actions.getBoundsInParent().getMinY()).isEqualTo(controller.prompt.getBoundsInParent().getMinY());
    }

    @Test
    void send_button_sends_the_prompt_and_clears_it() throws Exception {
        MainAppController controller = loadController(null);
        showControllerOnStage(controller);
        Button send = controller.sendButton;

        interact(() -> controller.prompt.setText("hello"));
        interact(send::fire);
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.prompt.getText()).isEmpty();
        then(controller.conversation.chats()).isNotEmpty();
        then(chatAt(controller, 0).messages()).isNotEmpty();
    }

    @Test
    void send_button_is_disabled_while_the_prompt_is_blank() throws Exception {
        MainAppController controller = loadController(null);
        Button send = controller.sendButton;
        then(send.isDisabled()).isTrue();

        interact(() -> controller.prompt.setText("   "));
        then(send.isDisabled()).isTrue();

        interact(() -> controller.prompt.setText("hello"));
        then(send.isDisabled()).isFalse();

        interact(() -> controller.prompt.clear());
        then(send.isDisabled()).isTrue();
    }

    @Test
    void new_chat_button_adds_an_active_empty_chat_and_focuses_the_prompt() throws Exception {
        MainAppController controller = loadController(null);
        showControllerOnStage(controller);
        WaitForAsyncUtils.waitForFxEvents();
        then(controller.conversation.chats()).hasSize(1);

        interact(() -> ((Button) controller.getRoot().lookup("#newChatButton")).fire());
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.conversation.chats()).hasSize(2);
        then(controller.conversation.activeChat()).isSameAs(controller.conversation.chats().get(1));
        then(controller.prompt.isFocused()).isTrue();
    }

    @Test
    void summarize_buttons_are_marked_todo_and_change_nothing() throws Exception {
        MainAppController controller = loadController(null);
        showControllerOnStage(controller);
        WaitForAsyncUtils.waitForFxEvents();
        Button summarize = (Button) controller.getRoot().lookup("#summarizeButton");
        Button summarizeInNewChat = (Button) controller.getRoot().lookup("#summarizeInNewChatButton");
        int chats = controller.conversation.chats().size();

        interact(summarize::fire);
        interact(summarizeInNewChat::fire);
        WaitForAsyncUtils.waitForFxEvents();

        then(summarize.getTooltip().getText()).endsWith("(TODO)");
        then(summarizeInNewChat.getTooltip().getText()).endsWith("(TODO)");
        then(controller.conversation.chats()).hasSize(chats);
    }

    @Test
    void new_chat_square_adds_an_active_empty_chat_and_focuses_the_prompt() throws Exception {
        MainAppController controller = loadController(null);
        CancellableTestActor actor = installCancellableActor(controller);
        showControllerOnStage(controller);
        startPrompt(controller, "first question");
        then(actor.started.await(5, TimeUnit.SECONDS)).isTrue();
        actor.finish();
        WaitForAsyncUtils.waitForFxEvents();
        interact(() -> controller.inputArea.requestFocus());

        interact(() -> ((Button) controller.conversation.lookup("#newChatSquare")).fire());
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.conversation.chats()).hasSize(2);
        then(controller.conversation.activeChat()).isSameAs(controller.conversation.chats().get(1));
        then(chatAt(controller, 1)).isNull();
        then(controller.prompt.isFocused()).isTrue();
    }

    @Test
    void new_chat_square_adds_a_chat_even_when_an_empty_one_is_already_there() throws Exception {
        MainAppController controller = loadController(null);
        showControllerOnStage(controller);
        WaitForAsyncUtils.waitForFxEvents();
        then(controller.conversation.chats()).hasSize(1);

        interact(() -> ((Button) controller.conversation.lookup("#newChatSquare")).fire());
        interact(() -> ((Button) controller.conversation.lookup("#newChatSquare")).fire());
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.conversation.chats()).hasSize(3);
        then(controller.conversation.activeChat()).isSameAs(controller.conversation.chats().get(2));
    }

    @Test
    void prompt_after_new_chat_square_goes_to_the_new_chat_and_leaves_the_old_one() throws Exception {
        MainAppController controller = loadController(null);
        CancellableTestActor actor = installCancellableActor(controller);
        showControllerOnStage(controller);
        startPrompt(controller, "first question");
        then(actor.started.await(5, TimeUnit.SECONDS)).isTrue();
        final Chat first = actor.currentChat;
        actor.finish();
        WaitForAsyncUtils.waitForFxEvents();

        interact(() -> ((Button) controller.conversation.lookup("#newChatSquare")).fire());
        WaitForAsyncUtils.waitForFxEvents();
        then(controller.conversation.chats()).hasSize(2);

        startPrompt(controller, "second question");
        Thread.sleep(100);
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.conversation.chats()).hasSize(2);
        then(chatAt(controller, 0)).isSameAs(first);
        then(first.messages()).hasSize(1);
        then(chatAt(controller, 1)).isNotSameAs(first);
    }

    @Test
    void prompt_goes_to_the_selected_chat_not_to_the_last_one() throws Exception {
        MainAppController controller = loadController(null);
        CancellableTestActor actor = installCancellableActor(controller);
        showControllerOnStage(controller);
        startPrompt(controller, "first question");
        then(actor.started.await(5, TimeUnit.SECONDS)).isTrue();
        final Chat first = actor.currentChat;
        actor.finish();
        interact(() -> ((Button) controller.conversation.lookup("#newChatSquare")).fire());
        WaitForAsyncUtils.waitForFxEvents();
        startPrompt(controller, "second question");
        Thread.sleep(100);
        WaitForAsyncUtils.waitForFxEvents();
        then(actor.currentChat).isNotSameAs(first);
        actor.finish();

        interact(() -> controller.conversation.select(controller.conversation.chats().get(0)));
        startPrompt(controller, "third question");
        Thread.sleep(100);
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.conversation.chats()).hasSize(2);
        then(actor.currentChat).isSameAs(first);
        then(first.messages()).hasSize(2);
    }

    @Test
    void stopping_one_chat_hides_only_its_activity_indicator_and_leaves_other_chat_running() throws Exception {
        MainAppController controller = loadController(null);
        CancellableTestActor actor = installCancellableActor(controller);
        showControllerOnStage(controller);

        // Start first chat
        startPrompt(controller, "first question");
        then(actor.started.await(5, TimeUnit.SECONDS)).isTrue();
        Chat firstChat = actor.currentChat;

        // Start second chat via ConversationManager.reset() + newChat()
        java.lang.reflect.Field cmField = MainAppController.class.getDeclaredField("conversationManager");
        cmField.setAccessible(true);
        ConversationManager cm = (ConversationManager) cmField.get(controller);
        interact(() -> {
            cm.reset();
            controller.conversation.newChat();
        });
        WaitForAsyncUtils.waitForFxEvents();
        startPrompt(controller, "second question");
        Thread.sleep(100);
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.conversation.chats()).hasSize(2);
        // Select first chat column
        interact(() -> controller.conversation.select(controller.conversation.chats().get(0)));
        WaitForAsyncUtils.waitForFxEvents();

        then(ringAt(controller, 0)).isTrue();
        then(ringAt(controller, 1)).isTrue();

        interact(() -> controller.conversation.fireEvent(keyEvent(KeyCode.ESCAPE)));
        WaitForAsyncUtils.waitForFxEvents();
        DialogPane dialog = dialogPaneWithContent("Stop the current chat?");
        interact(() -> dialogButton(dialog, "stop conversation").fire());
        WaitForAsyncUtils.waitForFxEvents();

        then(actor.cancelledChats).containsExactly(firstChat);
        then(ringAt(controller, 0)).isFalse();
        then(ringAt(controller, 1)).isTrue();

        actor.finish();
    }

    @Test
    void stop_while_ask_tools_question_is_waiting_removes_pane_cancels_question_and_prevents_follow_up_turn() throws Exception {
        MainAppController controller = loadController(null);
        showControllerOnStage(controller);

        java.util.concurrent.atomic.AtomicInteger modelCalls = new java.util.concurrent.atomic.AtomicInteger(0);
        CountDownLatch questionAsked = new CountDownLatch(1);
        ste.ai.viber.tools.ViberGUIAskTools askTools = new ste.ai.viber.tools.ViberGUIAskTools(node -> {
            controller.human(node);
            questionAsked.countDown();
        });
        dev.langchain4j.model.chat.StreamingChatModel model = new dev.langchain4j.model.chat.StreamingChatModel() {
            @Override
            public void chat(
                dev.langchain4j.model.chat.request.ChatRequest request,
                dev.langchain4j.model.chat.response.StreamingChatResponseHandler handler
            ) {
                int call = modelCalls.incrementAndGet();
                Thread t = new Thread(() -> {
                    try {
                        if (call == 1) {
                            dev.langchain4j.agent.tool.ToolExecutionRequest req =
                                dev.langchain4j.agent.tool.ToolExecutionRequest.builder()
                                    .id("ask-1")
                                    .name("AskQuestion")
                                    .arguments("{\"question\":\"What is the goal?\"}")
                                    .build();
                            handler.onCompleteResponse(dev.langchain4j.model.chat.response.ChatResponse.builder()
                                .aiMessage(dev.langchain4j.data.message.AiMessage.from(req))
                                .finishReason(dev.langchain4j.model.output.FinishReason.TOOL_EXECUTION)
                                .build());
                        } else {
                            handler.onCompleteResponse(dev.langchain4j.model.chat.response.ChatResponse.builder()
                                .aiMessage(dev.langchain4j.data.message.AiMessage.from("follow-up"))
                                .build());
                        }
                    } catch (java.util.concurrent.CancellationException ignored) {
                    }
                });
                t.setDaemon(true);
                t.start();
            }
        };

        ste.ai.viber.actor.ScopeActor scopeActor = new ste.ai.viber.actor.ScopeActor(
            model, askTools, new ste.llm.tools.fs.FileSystemTools(tmp)
        );
        java.lang.reflect.Field actorField = MainAppController.class.getDeclaredField("currentActor");
        actorField.setAccessible(true);
        actorField.set(controller, scopeActor);

        startPrompt(controller, "start scoping");
        then(questionAsked.await(5, TimeUnit.SECONDS)).isTrue();
        WaitForAsyncUtils.waitForFxEvents();

        VBox inputArea = controller.inputArea;
        then(inputArea.getChildren().stream().anyMatch(QuestionsPane.class::isInstance)).isTrue();

        interact(() -> controller.prompt.fireEvent(keyEvent(KeyCode.ESCAPE)));
        WaitForAsyncUtils.waitForFxEvents();
        DialogPane dialog = dialogPaneWithContent("Stop the current chat?");
        interact(() -> dialogButton(dialog, "stop conversation").fire());
        WaitForAsyncUtils.waitForFxEvents();

        Thread.sleep(150);
        WaitForAsyncUtils.waitForFxEvents();

        then(inputArea.getChildren().stream().anyMatch(QuestionsPane.class::isInstance)).isFalse();
        then(ring(controller)).isFalse();
        then(modelCalls.get()).isEqualTo(1);
    }

    private boolean hasOpenStopDialog() {
        return Window.getWindows().stream()
            .filter(Window::isShowing)
            .filter(w -> w.getScene() != null)
            .anyMatch(w -> w.getScene().getRoot().lookup(".dialog-pane") != null);
    }

    private boolean ringAt(MainAppController controller, int index) {
        return controller.conversation.chats().get(index).busy();
    }

    private CancellableTestActor installCancellableActor(MainAppController controller) throws Exception {
        CancellableTestActor actor = new CancellableTestActor();
        java.lang.reflect.Field actorField = MainAppController.class.getDeclaredField("currentActor");
        actorField.setAccessible(true);
        actorField.set(controller, actor);
        return actor;
    }

    private void showControllerOnStage(MainAppController controller) throws Exception {
        interact(() -> {
            stage.setScene(new Scene((Parent) controller.getRoot()));
            stage.show();
        });
        java.lang.reflect.Field ownerField = MainAppController.class.getDeclaredField("owner");
        ownerField.setAccessible(true);
        ownerField.set(controller, stage);
    }

    private void startPrompt(MainAppController controller, String text) throws Exception {
        java.lang.reflect.Method send = MainAppController.class.getDeclaredMethod("handleSend");
        send.setAccessible(true);
        interact(() -> {
            controller.prompt.setText(text);
            try {
                send.invoke(controller);
            } catch (ReflectiveOperationException e) {
                throw new RuntimeException(e);
            }
        });
    }

    private KeyEvent keyEvent(KeyCode code) {
        return new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false);
    }

    private static final class CancellableTestActor implements CancellableActor {
        private final CountDownLatch started = new CountDownLatch(1);
        private final java.util.concurrent.ConcurrentMap<Chat, CountDownLatch> chatLatches =
            new java.util.concurrent.ConcurrentHashMap<>();
        private final AtomicBoolean stopped = new AtomicBoolean();
        private final List<Chat> cancelledChats = new java.util.concurrent.CopyOnWriteArrayList<>();
        private volatile Chat currentChat;

        @Override
        public void chat(Chat chat, java.util.function.Consumer<ste.llm.chat.model.ChatMessage> onMessage) {
            currentChat = chat;
            CountDownLatch latch = chatLatches.computeIfAbsent(chat, ignored -> new CountDownLatch(1));
            started.countDown();
            try {
                latch.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException(e);
            }
        }

        @Override
        public boolean cancel(Chat chat) {
            cancelledChats.add(chat);
            stopped.set(true);
            CountDownLatch latch = chatLatches.get(chat);
            if (latch != null) {
                latch.countDown();
            }
            return true;
        }

        @Override
        public Conversation conversation() {
            return new Conversation();
        }

        void finish() {
            chatLatches.values().forEach(CountDownLatch::countDown);
        }
    }

    private boolean ring(MainAppController controller) {
        return controller.conversation.chats().get(0).busy();
    }

    private MainAppController loadController() {
        return loadController(null);
    }

    private MainAppController loadController(CLIOptions options) {
        return loadController(new Conversation(), options);
    }

    private MainAppController loadController(Conversation conversation, CLIOptions options) {
        try {
            return loadController(conversation, options, java.nio.file.Files.createTempDirectory("viber-chats"));
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    // the chats are saved under discussionBase, never in the project the tests run in
    private MainAppController loadController(Conversation conversation, CLIOptions options, Path discussionBase) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("MainAppWindow.fxml"));
            Parent root = loader.load();
            MainAppController controller = loader.getController();
            controller.discussionBase = discussionBase;
            AtomicReference<Stage> ownerRef = new AtomicReference<>();
            interact(() -> ownerRef.set(new Stage()));
            Stage owner = ownerRef.get();
            controller.initialize(conversation, options, owner);
            return controller;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void ask_tools_pane_appears_above_prompt_text_area() {
        // Given a controller with ScopeActor (which uses AskTools)
        CLIOptions options = new CLIOptions();
        options.key("test-key");
        MainAppController controller = loadController(new Conversation(), options);
        WaitForAsyncUtils.waitForFxEvents();

        VBox root = (VBox) controller.getRoot();
        then(root.getChildren()).hasAtLeastOneElementOfType(SplitPane.class);
        SplitPane splitPane = (SplitPane) root.getChildren().get(1);
        then(controller.conversation.getParent()).isSameAs(splitPane.getItems().get(0));
        VBox inputArea = controller.inputArea;
        HBox promptRow = (HBox) inputArea.getChildren().get(0);
        TextArea prompt = (TextArea) promptRow.getChildren().get(1);
        then(prompt.getId()).isEqualTo("prompt");

        // When human() is called with a QuestionsPane (simulating AskTool invocation)
        QuestionsPane questionsPane = new QuestionsPane();
        questionsPane.setToolName("AskQuestion");
        interact(() -> controller.human(questionsPane));
        WaitForAsyncUtils.waitForFxEvents();

        // Then the QuestionsPane should be inserted above the prompt within the input section
        then(inputArea.getChildren()).hasSize(2);
        then(inputArea.getChildren().get(0)).isSameAs(questionsPane);
        then(inputArea.getChildren().get(1)).isSameAs(promptRow);
    }

    @Test
    void multiple_choice_question_uses_content_height_when_window_has_space() {
        MainAppController controller = loadController(new Conversation(), null);
        VBox root = (VBox) controller.getRoot();
        QuestionsPane pane = new QuestionsPane();
        pane.questions.add(new Question(new ToolInvocationMessage(
            new InvocationJSONObject("AskMultipleChoice", new JSONObject(Map.of(
                "question", "Choose all applicable options",
                "options", List.of("Web", "Mobile", "Desktop")
            )))
        )));

        interact(() -> {
            controller.human(pane);
            stage.setScene(ste.ai.viber.test.FXTestSupport.styled(new Scene(root, 700, 800)));
            root.applyCss();
            root.layout();
        });

        then(pane.getHeight()).isLessThan(500);
    }

    @Test
    void ask_tools_pane_expands_when_input_section_is_resized() {
        MainAppController controller = loadController(new Conversation(), null);
        VBox root = (VBox) controller.getRoot();
        SplitPane splitPane = (SplitPane) root.getChildren().get(1);
        VBox inputArea = controller.inputArea;
        HBox promptRow = (HBox) inputArea.getChildren().get(0);
        TextArea prompt = (TextArea) promptRow.getChildren().get(1);
        QuestionsPane pane = new QuestionsPane();
        pane.questions.add(new Question(new ToolInvocationMessage(
            new InvocationJSONObject("AskQuestion", new JSONObject(Map.of(
                "question", "What should the application do?"
            )))
        )));
        double[] paneHeights = new double[2];

        interact(() -> {
            controller.human(pane);
            stage.setScene(ste.ai.viber.test.FXTestSupport.styled(new Scene(root, 700, 900)));
            stage.show();
            root.applyCss();
            root.resize(700, 900);
            root.layout();
            splitPane.setDividerPositions(0.75);
            root.layout();
            paneHeights[0] = pane.getHeight();

            splitPane.setDividerPositions(0.55);
            root.resize(700, 900);
            root.layout();
            paneHeights[1] = pane.getHeight();
        });

        then(prompt.getHeight()).isEqualTo(75);
        then(paneHeights[1]).isGreaterThan(paneHeights[0]);

        interact(() -> inputArea.getChildren().remove(pane));

        then(VBox.getVgrow(promptRow)).isEqualTo(Priority.ALWAYS);
        then(prompt.getPrefHeight()).isEqualTo(Region.USE_COMPUTED_SIZE);
    }

    // ------------------------------------------------------------ chat persistence

    @Test
    void saved_chats_are_restored_in_order_with_collapsed_ones_collapsed(@TempDir Path base) {
        final ste.ai.viber.persistence.DiscussionStore store = new ste.ai.viber.persistence.DiscussionStore(base);
        final Chat open = new Chat(new PromptMessage("open chat"));
        open.addMessage(new ste.llm.chat.model.ReplyMessage("an answer"));
        open.tokenUsage(new ste.llm.chat.model.ChatTokenUsage(1200, 300, 1500, 1500));
        final Chat archived = new Chat(new PromptMessage("collapsed chat"));
        store.save(open);
        store.save(archived);
        store.saveDiscussion(java.util.List.of(
            new ste.ai.viber.persistence.DiscussionStore.Entry(open.id(), false),
            new ste.ai.viber.persistence.DiscussionStore.Entry(archived.id(), true)
        ));

        final MainAppController controller = loadController(new Conversation(), null, base);
        WaitForAsyncUtils.waitForFxEvents();

        final java.util.List<ste.ai.viber.persistence.ChatColumns.ChatState> states = controller.conversation.chatStates();
        then(states).extracting((state) -> state.chat().id()).containsExactly(open.id(), archived.id());
        then(states).extracting(ste.ai.viber.persistence.ChatColumns.ChatState::collapsed).containsExactly(false, true);
        then(states.get(0).chat().messages()).hasSize(2);
        then(controller.conversation.messageExpanded(states.get(0).chat(), states.get(0).chat().messages().get(0))).contains(true);
        then(controller.conversation.messageExpanded(states.get(0).chat(), states.get(0).chat().messages().get(1))).contains(false);
        then(controller.conversation.usageOf(states.get(0).chat()).inputValueProperty().get()).isNotBlank();
        then(controller.persistenceAlert).isNull();
    }

    @Test
    void with_nothing_saved_viber_starts_with_an_empty_chat_and_writes_nothing(@TempDir Path base) {
        final MainAppController controller = loadController(new Conversation(), null, base);
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.conversation.chats()).hasSize(1);
        then(controller.conversation.chatStates()).isEmpty();
        then(base.resolve(".viber")).doesNotExist();
    }

    @Test
    void a_new_chat_and_its_collapsing_are_saved(@TempDir Path base) throws Exception {
        final MainAppController controller = loadController(new Conversation(), null, base);
        WaitForAsyncUtils.waitForFxEvents();
        final Chat chat = new Chat(new PromptMessage("a new chat"));

        controller.conversation.render(chat);
        WaitForAsyncUtils.waitForFxEvents();
        chat.addMessage(new ste.llm.chat.model.ReplyMessage("saved too"));

        final Path folder = base.resolve(".viber/discussions/default");
        then(folder.resolve("chats/" + chat.id() + ".json")).exists();
        then(java.nio.file.Files.readString(folder.resolve("chats/" + chat.id() + ".json"))).contains("saved too");

        interact(() -> controller.conversation.collapse(chat, true));

        final ste.ai.viber.persistence.DiscussionStore.Loaded loaded = new ste.ai.viber.persistence.DiscussionStore(base).load();
        then(loaded.chats()).extracting((c) -> c.chat().id()).containsExactly(chat.id());
        then(loaded.chats().get(0).collapsed()).isTrue();
    }

    @Test
    void an_unreadable_chat_is_reported_and_the_others_restored(@TempDir Path base) throws Exception {
        final ste.ai.viber.persistence.DiscussionStore store = new ste.ai.viber.persistence.DiscussionStore(base);
        final Chat good = new Chat(new PromptMessage("good"));
        final Chat bad = new Chat(new PromptMessage("bad"));
        store.save(good);
        store.save(bad);
        store.saveDiscussion(java.util.List.of(
            new ste.ai.viber.persistence.DiscussionStore.Entry(good.id(), false),
            new ste.ai.viber.persistence.DiscussionStore.Entry(bad.id(), false)
        ));
        final Path badFile = base.resolve(".viber/discussions/default/chats/" + bad.id() + ".json");
        java.nio.file.Files.writeString(badFile, "{corrupt");

        final MainAppController controller = loadController(new Conversation(), null, base);
        WaitForAsyncUtils.waitForFxEvents();

        then(controller.conversation.chatStates()).extracting((state) -> state.chat().id()).containsExactly(good.id());
        then(controller.persistenceAlert).isNotNull();
        then(controller.persistenceAlert.getContentText()).contains(bad.id());
        then(java.nio.file.Files.readString(badFile)).isEqualTo("{corrupt");
        interact(() -> controller.persistenceAlert.close());
    }

    @Test
    void open_project_menu_item_has_the_shortcut() throws Exception {
        MainAppController controller = loadController(null);

        then(controller.openProjectMenuItem.getAccelerator())
            .isEqualTo(javafx.scene.input.KeyCombination.keyCombination("Shortcut+Shift+O"));
    }

    @Test
    void project_chooser_starts_beside_the_current_project(@org.junit.jupiter.api.io.TempDir Path dir) throws Exception {
        CLIOptions options = new CLIOptions();
        options.project(java.nio.file.Files.createDirectory(dir.resolve("acme")));
        MainAppController controller = loadController(options);
        AtomicReference<java.io.File> initial = new AtomicReference<>();

        interact(() -> initial.set(controller.projectChooser().getInitialDirectory()));

        then(initial.get()).isEqualTo(dir.toFile());
    }

    @Test
    void picked_project_is_opened_without_server_when_not_connected() throws Exception {
        MainAppController controller = loadController(null);
        RecordingLauncher launcher = new RecordingLauncher(null);
        controller.windowLauncher = launcher;
        controller.projectPicker = () -> java.util.Optional.of(Path.of("/work/beta"));

        interact(() -> controller.openProjectMenuItem.fire());

        then(launcher.project).isEqualTo(Path.of("/work/beta"));
        then(launcher.mcp).isNull();
    }

    @Test
    void picked_project_is_opened_on_the_connected_server() throws Exception {
        MainAppController controller = loadController(null);
        DiscoveredServer server = new DiscoveredServer("Uzzo", "127.0.0.1", 8990, "/mcp", "");
        RecordingLauncher launcher = new RecordingLauncher(null);
        controller.windowLauncher = launcher;
        controller.projectPicker = () -> java.util.Optional.of(Path.of("/work/beta"));
        CountDownLatch connected = new CountDownLatch(1);

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            controller.mcpStartup(new McpStartup(executor, () -> List.of(server), selected -> {
                connected.countDown();
                return testMcpSession();
            }));

            interact(controller::discoverMcpServers);
            then(connected.await(2, TimeUnit.SECONDS)).isTrue();
        }
        WaitForAsyncUtils.waitForFxEvents();
        interact(controller::openProjectInNewWindow);

        then(launcher.mcp).isEqualTo(java.net.URI.create("http://127.0.0.1:8990/mcp"));
        interact(controller::closeMcpSession);
    }

    @Test
    void cancelling_the_project_picker_starts_nothing() throws Exception {
        MainAppController controller = loadController(null);
        RecordingLauncher launcher = new RecordingLauncher(null);
        controller.windowLauncher = launcher;
        controller.projectPicker = java.util.Optional::empty;

        interact(controller::openProjectInNewWindow);

        then(launcher.project).isNull();
    }

    @Test
    void the_current_project_is_not_opened_again(@TempDir Path dir) throws Exception {
        CLIOptions options = new CLIOptions();
        options.project(dir);
        MainAppController controller = loadController(options);
        RecordingLauncher launcher = new RecordingLauncher(null);
        controller.windowLauncher = launcher;
        controller.projectPicker = () -> java.util.Optional.of(dir.resolve("."));

        interact(controller::openProjectInNewWindow);

        then(launcher.project).isNull();
        then(controller.projectErrorAlert.getContentText()).contains("open in this window");
        interact(controller.projectErrorAlert::close);
    }

    @Test
    void failure_to_start_the_new_viber_is_reported() throws Exception {
        MainAppController controller = loadController(null);
        controller.windowLauncher = new RecordingLauncher(new java.io.IOException("no java"));
        controller.projectPicker = () -> java.util.Optional.of(Path.of("/work/beta"));

        interact(controller::openProjectInNewWindow);

        then(controller.projectErrorAlert.getContentText()).contains("/work/beta").contains("no java");
        interact(controller.projectErrorAlert::close);
    }

    private static class RecordingLauncher extends ProjectWindowLauncher {
        private final java.io.IOException failure;
        private Path project;
        private java.net.URI mcp;

        RecordingLauncher(java.io.IOException failure) {
            super(List.of());
            this.failure = failure;
        }

        @Override
        void open(Path project, java.net.URI mcp) throws java.io.IOException {
            if (failure != null) {
                throw failure;
            }
            this.project = project;
            this.mcp = mcp;
        }
    }
}
