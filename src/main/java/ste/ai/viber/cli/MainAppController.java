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

import ste.ai.viber.util.StartupTrace;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import javafx.stage.DirectoryChooser;
import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.RotateTransition;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.Tooltip;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.Node;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;
import ste.ai.viber.actor.Actor;
import ste.ai.viber.actor.AgentActorBase;
import ste.ai.viber.actor.CancellableActor;
import ste.ai.viber.actor.ChatModels;
import ste.ai.viber.actor.CodingActor;
import ste.ai.viber.actor.FXActor;
import ste.ai.viber.actor.LangChain4jActor;
import ste.ai.viber.actor.ScopeActor;
import ste.ai.viber.actor.StoryActor;
import ste.ai.viber.storyeditor.StoryCatalog;
import ste.ai.viber.storyeditor.StoryEntry;
import ste.ai.viber.cli.command.CLIOptions;
import ste.ai.viber.renderer.CanvasBar;
import ste.ai.viber.renderer.ChatCanvas;
import ste.ai.viber.renderer.GUIRenderer;
import ste.ai.viber.renderer.QuestionsPane;
import ste.ai.viber.renderer.StoryLinks;
import ste.fx.control.radialmenu.MenuItem;
import ste.fx.control.radialmenu.RadialMenu;
import ste.llm.chat.model.Chat;
import ste.llm.chat.model.Conversation;
import ste.llm.chat.model.ErrorMessage;
import dev.langchain4j.model.chat.StreamingChatModel;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.net.URI;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import ste.ai.viber.tools.ViberGUIAskTools;
import ste.ai.viber.mcp.McpSession;
import ste.ai.viber.mcp.McpStartup;
import ste.ai.viber.persistence.ChatPersistence;
import ste.ai.viber.persistence.DiscussionStore;
import ste.ai.viber.mcp.McpToolProvider;
import ste.ai.viber.sound.SoundPlayer;
import ste.ai.viber.sound.SoundSettings;
import ste.ai.viber.sound.SettingsDialog;
import dev.langchain4j.service.tool.ToolProvider;
import java.nio.file.Paths;
import ste.llm.tools.fs.FileSystemTools;
import ste.llm.tools.Tool;
import ste.uzzo.mcp.client.DiscoveredServer;
import java.util.logging.Level;
import java.util.logging.Logger;



public class MainAppController implements Constants {

    private static final Logger LOG = Logger.getLogger(MainAppController.class.getName());
    private static final double ASK_TOOL_PROMPT_HEIGHT = 75;
    private static final double RADIAL_SIZE = 125;
    private static final double HUB_SIZE = 15;

    @FXML
    VBox root;

    @FXML
    GUIRenderer conversation;

    @FXML
    TextArea prompt;

    @FXML
    HBox promptRow;

    @FXML
    StackPane radialSlot;

    @FXML
    VBox inputArea;

    @FXML
    VBox usageBox;

    @FXML
    Label usageContext;

    @FXML
    Label usageModel;

    @FXML
    Label usageIn;

    @FXML
    Label usageOut;

    final javafx.scene.control.Tooltip usageTooltip = new javafx.scene.control.Tooltip();

    @FXML
    VBox canvasBarSlot;

    @FXML
    Label promptTarget;

    @FXML
    HBox statusLine;

    @FXML
    Label projectName;

    @FXML
    Label workingDirectory;

    @FXML
    Label mcpConnectionStatus;

    @FXML
    Button mcpReconnectButton;

    @FXML
    VBox promptActions;

    @FXML
    Button sendButton;

    @FXML
    Button summarizeButton;

    @FXML
    Button summarizeInNewChatButton;

    @FXML
    Button newChatButton;

    @FXML
    CheckMenuItem fxActorItem;

    @FXML
    CheckMenuItem langChain4jActorItem;

    @FXML
    CheckMenuItem scopeAgentItem;

    @FXML
    CheckMenuItem storyAgentItem;

    @FXML
    CheckMenuItem codingActorItem;

    @FXML
    javafx.scene.control.MenuItem settingsMenuItem;

    @FXML
    javafx.scene.control.MenuItem openProjectMenuItem;

    @FXML
    javafx.scene.control.MenuItem quitMenuItem;

    @FXML
    javafx.scene.control.MenuItem editStoryMenuItem;

    @FXML
    javafx.scene.control.MenuItem newStoryMenuItem;

    @FXML
    javafx.scene.control.MenuItem aboutMenuItem;

    private Conversation conversationModel;
    private final ConversationManager conversationManager = new ConversationManager();
    private Actor currentActor;
    private Chat actorMemoryChat;
    private CLIOptions options;
    private ActorType currentActorType = ActorType.FX;
    private boolean switching = false;
    private DevModeWindow devModeWindow;
    private Stage owner;
    private RadialMenu radialMenu;
    private Label radialHub;
    private RadialMode radialMode;
    private String radialError;
    private PromptHistory promptHistory;
    private McpStartup mcpStartup;
    // The project base directory, from --project or user.dir; set at initialization
    private Path baseDirectory;
    private McpSession mcpSession;
    // The URL of the server of mcpSession
    private URI mcpServerUrl;
    // Starts Viber on another project; replaced by tests
    ProjectWindowLauncher windowLauncher;
    // Asks the user for the directory of another project; replaced by tests
    Supplier<Optional<Path>> projectPicker = this::pickProject;
    // The last error shown when a new window could not be opened
    Alert projectErrorAlert;
    private ToolProvider mcpToolProvider;
    private boolean mcpConnectionEstablished;
    private boolean mcpShuttingDown;
    private boolean mcpDiscoveryInProgress;
    private RotateTransition mcpReconnectSpin;
    static final String MCP_CONNECTING_STYLE = "connecting";
    private SoundPlayer soundPlayer;
    private SoundSettings soundSettings;
    private ChatSettings chatSettings;
    private McpSettings mcpSettings;
    private SettingsDialog settingsDialog;
    // The folder of the stories; the base directory's uzz/stories when null. Set by tests.
    Path storiesRoot;
    // The directory whose .viber folder keeps the chats; the base directory when null. Set by tests.
    Path discussionBase;
    // Saves the chats of the canvas at every change
    private ChatPersistence chatPersistence;
    // The last warning about saving or restoring chats
    Alert persistenceAlert;
    // The last story dialog or message shown from the Uzzo menu
    javafx.scene.control.Dialog<?> storyDialog;
    // The last story editor window opened from the Uzzo menu
    StoryEditorWindow storyEditorWindow;
    private final java.util.List<StoryEditorWindow> storyEditorWindows = new java.util.ArrayList<>();
    // Agent instances capture their tool provider, so refresh after each successful connection.
    private boolean agentNeedsMcpRefresh;

    // Stop confirmation dialog tracking for auto-close
    private Alert stopConfirmationDialog;
    private Chat currentStopChat;
    private ChatCanvas.ChatColumn routedColumn;
    private ste.ai.viber.usage.ChatUsage shownUsage;

    private void routePromptToActiveChat() {
        final ChatCanvas.ChatColumn active = conversation.activeChat();
        // a column being created has no chat yet: it is routed once it is complete
        if (active != routedColumn && (active == null || active.data() != null)) {
            routedColumn = active;
            conversationManager.select(conversation.selectedChat());
        }
    }

    // the label below the radial follows the usage of the selected chat
    private void showSelectedChatUsage() {
        final ste.ai.viber.usage.ChatUsage usage = conversation.usageOf(conversation.selectedChat());
        if (usage == shownUsage) {
            return;
        }
        shownUsage = usage;
        usageContext.textProperty().unbind();
        usageIn.textProperty().unbind();
        usageOut.textProperty().unbind();
        usageTooltip.textProperty().unbind();
        usageBox.setVisible(usage != null);
        if (usage != null) {
            usageContext.textProperty().bind(usage.contextValueProperty());
            usageIn.textProperty().bind(usage.inputValueProperty());
            usageOut.textProperty().bind(usage.outputValueProperty());
            usageTooltip.textProperty().bind(usage.detailsProperty());
        }
    }

    private void updatePromptTarget() {
        final ChatCanvas.ChatColumn active = conversation.activeChat();
        promptTarget.setText(active == null ? "To: -" : "To: #" + active.number() + " " + active.title());
    }

    public void initialize(Conversation conversation, CLIOptions options, Stage owner) {
        this.conversationModel = conversation;
        this.options = options;
        this.baseDirectory = options != null
            ? options.project() : new CLIOptions().project();
        canvasBarSlot.getChildren().setAll(new CanvasBar(this.conversation));
        promptTarget.setPadding(new javafx.geometry.Insets(4, 10, 0, RADIAL_SIZE + 20));
        this.conversation.onChange(this::updatePromptTarget);
        this.conversation.onChange(this::routePromptToActiveChat);
        this.conversation.onChange(this::showSelectedChatUsage);
        javafx.scene.control.Tooltip.install(usageBox, usageTooltip);
        // the model as given on the command line; a long name is truncated, its tooltip shows it in full
        final String model = (options != null) ? options.model() : new CLIOptions().model();
        usageModel.setText(model);
        usageModel.setTooltip(new javafx.scene.control.Tooltip(model));
        usageModel.setTextOverrun(javafx.scene.control.OverrunStyle.ELLIPSIS);
        usageModel.setMaxWidth(RADIAL_SIZE + 10);
        usageBox.setMaxWidth(RADIAL_SIZE + 10);
        usageBox.setVisible(false);
        javafx.scene.layout.VBox.setMargin(usageBox, new javafx.geometry.Insets(0, 0, 0, 10));
        showSelectedChatUsage();
        this.conversation.newChatHandler(this::startNewChat);
        updatePromptTarget();
        inputArea.getChildren().addListener((ListChangeListener<Node>) change -> updateAskToolLayout());

        if (!hasApiKey()) {
            FXActor fxActor = new FXActor(conversationModel, this.conversation);
            fxActor.askToolConsumer(this::human);
            this.currentActor = fxActor;
            this.currentActorType = ActorType.FX;
        } else {
            this.currentActor = createLangChain4jActor();
            this.currentActorType = ActorType.LANGCHAIN4J;
        }

        this.owner = owner;

        if (currentActor instanceof FXActor fxActor) {
            fxActor.renderer(this.conversation);
            if (owner != null && devModeWindow == null) {
                final javafx.beans.value.ChangeListener<Boolean>[] listener = new javafx.beans.value.ChangeListener[1];
                listener[0] = (obs, oldVal, newVal) -> {
                    if (newVal && devModeWindow == null) {
                        owner.showingProperty().removeListener(listener[0]);
                        devModeWindow = new DevModeWindow(fxActor, conversation, owner, defaultTools(), conversationManager);
                        devModeWindow.show();
                    }
                };
                owner.showingProperty().addListener(listener[0]);
            }
        }

        this.conversation.forgetHandler(this::forget);
        this.conversation.storyLinks(new StoryLinks(
            () -> new StoryCatalog(storiesRoot()).ids(), this::openLinkedStory));
        chatSettings = new ChatSettings();
        mcpSettings = new McpSettings();
        this.conversation.messageOrder(chatSettings.messageOrder());
        this.conversation.backgroundPattern(chatSettings.backgroundPattern());
        StartupTrace.mark("reading chats");
        final DiscussionStore.Loaded restored = restoreChats(conversation);
        StartupTrace.mark("chats read");
        this.conversation.restoring(
            restored.chats().stream().map(DiscussionStore.StoredChat::chat).toList(),
            restored.chats().stream().filter(DiscussionStore.StoredChat::collapsed)
                .map(DiscussionStore.StoredChat::chat).toList()
        );
        this.conversation.render(conversation);
        Platform.runLater(() -> startChatPersistence(restored));

        updateActorMenuSelection();

        initializeRadialSelector();

        statusLine(new ProjectInfo(baseDirectory));
        updateMcpConnectionStatus(null);

        soundSettings = new SoundSettings();
        soundPlayer = new SoundPlayer();
        soundSettings.applyTo(soundPlayer);

        promptHistory = new PromptHistory();
        initializePromptHistoryNavigation();

        fxActorItem.setOnAction(e -> {
            switchToFXActor();
            onMenuActorSwitch(false);
        });
        langChain4jActorItem.setOnAction(e -> {
            switchToLangChain4jActor();
            onMenuActorSwitch(false);
        });
        scopeAgentItem.setOnAction(e -> {
            switchToScopeActor();
            onMenuActorSwitch(true);
        });
        storyAgentItem.setOnAction(e -> {
            switchToStoryActor();
            onMenuActorSwitch(true);
        });
        codingActorItem.setOnAction(e -> {
            switchToCodingActor();
            onMenuActorSwitch(true);
        });

        quitMenuItem.setOnAction(e -> Platform.exit());
        windowLauncher = new ProjectWindowLauncher(options != null ? options.arguments() : List.of());
        openProjectMenuItem.setOnAction(e -> openProjectInNewWindow());
        aboutMenuItem.setOnAction(e -> showAboutDialog());
        settingsMenuItem.setOnAction(e -> showSettingsDialog());
        editStoryMenuItem.setOnAction(e -> showStorySearch());
        newStoryMenuItem.setOnAction(e -> showNewStory());

        sendButton.disableProperty().bind(Bindings.createBooleanBinding(
            () -> prompt.getText() == null || prompt.getText().isBlank()
                || this.conversation.selectedChatLoadingProperty().get(),
            prompt.textProperty(), this.conversation.selectedChatLoadingProperty()));
        sendButton.setOnAction(e -> handleSend());
        newChatButton.setOnAction(e -> startNewChat());
        // Summarize and Summarize in a new Chat are not implemented yet, like the buttons of the chat action tab
        summarizeButton.setOnAction(e -> { });
        summarizeInNewChatButton.setOnAction(e -> { });

        prompt.setOnKeyPressed(e -> {
            if (e.isControlDown() && e.getCode() == KeyCode.ENTER) {
                handleSend();
                e.consume();
                return;
            }
            if (e.getCode() == KeyCode.ESCAPE) {
                handleEscapeStopRequest();
                e.consume();
                return;
            }
            if (e.isControlDown() && e.getCode() == KeyCode.UP) {
                final String previous = promptHistory.previous();
                if (previous != null) {
                    prompt.setText(previous);
                    prompt.positionCaret(previous.length());
                }
                e.consume();
                return;
            }
            if (e.isControlDown() && e.getCode() == KeyCode.DOWN) {
                final String next = promptHistory.next();
                if (next != null) {
                    prompt.setText(next);
                    prompt.positionCaret(next.length());
                }
                e.consume();
            }
        });

        this.conversation.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ESCAPE) {
                handleEscapeStopRequest();
                e.consume();
            }
        });
    }

    private void initializePromptHistoryNavigation() {
        prompt.focusedProperty().addListener((obs, was, now) -> {
            if (!now) {
                promptHistory.resetNavigation();
            }
        });
    }

    // adds the chats saved in the project to the conversation, before it is rendered
    private DiscussionStore.Loaded restoreChats(final Conversation conversation) {
        final DiscussionStore store = new DiscussionStore(discussionBase != null ? discussionBase : baseDirectory);
        final DiscussionStore.Loaded restored = store.load();
        restored.chats().forEach((stored) -> conversation.addChat(stored.chat()));
        chatPersistence = new ChatPersistence(store, this.conversation,
            (error) -> Platform.runLater(() -> showPersistenceWarning("Chat not saved", error)));
        chatPersistence.restored(restored.chats());
        return restored;
    }

    // runs once the restored chats are on the canvas: collapses those saved collapsed
    // and starts saving
    private void startChatPersistence(final DiscussionStore.Loaded restored) {
        restored.chats().stream().filter(DiscussionStore.StoredChat::collapsed)
            .forEach((stored) -> this.conversation.collapse(stored.chat(), true));
        chatPersistence.start();
        StartupTrace.mark("persistence started");
        if (!restored.errors().isEmpty()) {
            showPersistenceWarning("Chats not restored", String.join("\n", restored.errors()));
        }
    }

    private void showPersistenceWarning(final String title, final String message) {
        LOG.warning(title + ": " + message);
        persistenceAlert = new Alert(Alert.AlertType.WARNING);
        persistenceAlert.setTitle(title);
        persistenceAlert.setHeaderText(null);
        persistenceAlert.setContentText(message);
        if (owner != null && owner.getScene() != null) {
            persistenceAlert.initOwner(owner);
        }
        persistenceAlert.show();
    }

    private boolean forget(Chat chat) {
        // dropping the chat from the conversation; its saved file is deleted when its column goes
        conversationModel.removeChat(chat);
        return true;
    }

    public javafx.scene.Node getRoot() {
        return root;
    }

    /**
     * Shows the given project in the status line: its name and the full
     * absolute path of its working directory (the path is also available as a
     * tooltip, as it may be truncated in the middle to fit the window).
     *
     * @param project the project to show
     */
    void statusLine(final ProjectInfo project) {
        final String path = project.workingDirectory().toString();

        projectName.setText("Project: " + project.name());
        workingDirectory.setText(path);
        workingDirectory.setTooltip(new Tooltip(path));
    }

    private void updateMcpConnectionStatus(String serverName) {
        mcpConnectionStatus.setText(serverName == null
            ? "MCP: None"
            : "MCP: " + serverName);
    }

    void showAboutDialog() {
        new AboutDialog(owner, baseDirectory).show();
    }

    /** Opens the story search form, or tells the user that the knowledge base is missing. */
    void showStorySearch() {
        final StoryCatalog catalog = new StoryCatalog(storiesRoot());
        if (!catalog.exists()) {
            final Alert alert = new Alert(Alert.AlertType.INFORMATION,
                "Knowledge base not found: " + catalog.root());
            alert.setHeaderText(null);
            alert.initOwner(owner);
            storyDialog = alert;
            alert.show();
            return;
        }
        final StorySearchDialog dialog = new StorySearchDialog(owner, catalog);
        storyDialog = dialog;
        dialog.resultProperty().addListener((observable, old, entry) -> {
            if (entry != null) {
                openStory(entry);
            }
        });
        dialog.show();
    }

    /** Opens the editor on an empty story with the next free id, or tells that the knowledge base is missing. */
    void showNewStory() {
        final StoryCatalog catalog = new StoryCatalog(storiesRoot());
        storyEditorWindow = null;
        if (!catalog.exists()) {
            final Alert alert = new Alert(Alert.AlertType.INFORMATION,
                "Knowledge base not found: " + catalog.root());
            alert.setHeaderText(null);
            alert.initOwner(owner);
            storyDialog = alert;
            alert.show();
            return;
        }
        storyEditorWindow = new StoryEditorWindow(owner, catalog, catalog.nextId());
        storyEditorWindows.add(storyEditorWindow);
        storyEditorWindow.show();
    }

    /**
     * Opens the story a link in a message points to, raising its editor window
     * if it is already open.
     */
    void openLinkedStory(final String id) {
        final StoryEntry entry = new StoryCatalog(storiesRoot()).entries().stream()
            .filter(e -> e.id().equals(id)).findFirst().orElse(null);
        if (entry == null) {
            final Alert alert = new Alert(Alert.AlertType.ERROR,
                "Cannot open " + id + ": the story was not found");
            alert.setHeaderText(null);
            alert.initOwner(owner);
            storyDialog = alert;
            alert.show();
            return;
        }
        storyEditorWindows.removeIf(window -> !window.isShowing());
        for (final StoryEditorWindow window : storyEditorWindows) {
            if (entry.file().equals(window.file())) {
                storyEditorWindow = window;
                window.setIconified(false);
                window.toFront();
                window.requestFocus();
                return;
            }
        }
        openStory(entry);
    }

    private void openStory(final StoryEntry entry) {
        storyEditorWindow = null;
        final StoryEditorWindow window = new StoryEditorWindow(owner, entry);
        if (window.error() != null) {
            final Alert alert = new Alert(Alert.AlertType.ERROR,
                "Cannot open " + entry.label() + ": " + window.error().getMessage());
            alert.setHeaderText(null);
            alert.initOwner(owner);
            storyDialog = alert;
            alert.show();
            return;
        }
        storyEditorWindow = window;
        storyEditorWindows.add(window);
        window.show();
    }

    /**
     * Asks for a project directory and opens it in a new Viber, connected to
     * the same MCP server as this one, if any. The current project is refused:
     * two Vibers would overwrite each other's chats.
     */
    void openProjectInNewWindow() {
        projectPicker.get().ifPresent(project -> {
            if (isCurrentProject(project)) {
                showProjectError(Alert.AlertType.WARNING, project + " is the project open in this window.");
                return;
            }
            try {
                windowLauncher.open(project, mcpSession != null ? mcpServerUrl : null);
            } catch (IOException e) {
                LOG.log(Level.WARNING, "Could not open " + project + " in a new window", e);
                showProjectError(Alert.AlertType.ERROR,
                    "Could not open " + project + " in a new window: " + e.getMessage());
            }
        });
    }

    // true also when the current project is reached by another path, such as a link
    private boolean isCurrentProject(final Path project) {
        try {
            return Files.isSameFile(project, baseDirectory);
        } catch (IOException e) {
            LOG.log(Level.FINE, "Could not compare " + project + " with " + baseDirectory, e);
            return false;
        }
    }

    private void showProjectError(final Alert.AlertType type, final String message) {
        projectErrorAlert = new Alert(type);
        projectErrorAlert.setTitle("Open project failed");
        projectErrorAlert.setHeaderText(null);
        projectErrorAlert.setContentText(message);
        if (owner != null && owner.getScene() != null) {
            projectErrorAlert.initOwner(owner);
        }
        projectErrorAlert.show();
    }

    /** @return the chooser of another project, starting beside the current one */
    DirectoryChooser projectChooser() {
        final DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Open Project in New Window");
        final Path parent = baseDirectory.getParent();
        if (parent != null && Files.isDirectory(parent)) {
            chooser.setInitialDirectory(parent.toFile());
        }
        return chooser;
    }

    private Optional<Path> pickProject() {
        return Optional.ofNullable(projectChooser().showDialog(owner)).map(File::toPath);
    }

    /** @return the folder of the stories: {@code uzz/stories} under the project base directory unless set by tests */
    Path storiesRoot() {
        return storiesRoot != null
            ? storiesRoot : baseDirectory.resolve("uzz").resolve("stories");
    }

    void showSettingsDialog() {
        settingsDialog = new SettingsDialog(owner, soundPlayer, soundSettings, chatSettings, mcpSettings);
        settingsDialog.onBackgroundPatternPreview(conversation::backgroundPattern);
        settingsDialog.showAndWait();
        if (settingsDialog.confirmed()) {
            settingsDialog.apply();
            conversation.messageOrder(chatSettings.messageOrder());
            conversation.backgroundPattern(chatSettings.backgroundPattern());
        }
    }

    private void maybePlaySoundAfterRoundTrip(Chat chat) {
        if (soundPlayer.muted() || soundSettings.soundName() == null) {
            return;
        }
        if (owner != null && owner.isFocused()) {
            return;
        }
        soundPlayer.play(soundSettings.soundName());
    }

    Label radialHub() {
        return radialHub;
    }

    public boolean isScopePhaseActive() {
        return currentActorType == ActorType.SCOPE;
    }

    public String getCurrentActorType() {
        return currentActorType.label();
    }

    void discoverMcpServers() {
        if (mcpShuttingDown || mcpDiscoveryInProgress) {
            return;
        }
        setMcpBusy(true);
        mcpStartup().discover().whenComplete((servers, error) -> Platform.runLater(() -> {
            if (mcpShuttingDown) {
                finishMcpDiscovery();
                return;
            }
            if (error != null) {
                LOG.log(Level.WARNING, "MCP server discovery failed", unwrap(error));
                finishMcpDiscovery();
                return;
            }
            if (servers.isEmpty()) {
                finishMcpDiscovery();
                return;
            }

            if (servers.size() == 1) {
                connectToMcpServer(servers.getFirst());
            } else {
                chooseMcpServer(servers);
            }
        }));
    }

    /**
     * Starts MCP at application startup: connects to the server given with --mcp,
     * or discovers servers when none was given.
     */
    void startMcp() {
        if (options != null && options.mcp() != null) {
            connectToMcpServer(options.mcp());
        } else {
            discoverMcpServers();
        }
    }

    private void connectToMcpServer(URI url) {
        if (mcpShuttingDown || mcpDiscoveryInProgress) {
            return;
        }
        setMcpBusy(true);
        connectToMcpUrl(url);
    }

    private void connectToMcpUrl(URI url) {
        String serverName = url.toString();
        connectToMcpServer(serverName, url, mcpStartup().connect(url), failure -> {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("UzzoMCP connection failed");
            alert.setHeaderText(null);
            alert.setContentText("Could not connect to MCP server " + serverName + ": " + reason(failure));
            if (owner != null && owner.getScene() != null) {
                alert.initOwner(owner);
            }
            alert.show();
        });
    }

    /**
     * @return the MCP startup handler; by default it registers on the project base directory
     */
    McpStartup mcpStartup() {
        if (mcpStartup == null) {
            mcpStartup = new McpStartup(baseDirectory).mavenBuilds(mcpSettings::mavenBuilds);
        }
        return mcpStartup;
    }

    void mcpStartup(McpStartup startup) {
        this.mcpStartup = startup;
    }

    void closeMcpSession() {
        mcpShuttingDown = true;
        disconnectMcpSession();
    }

    @FXML
    void reconnectMcpServer() {
        if (mcpShuttingDown || mcpDiscoveryInProgress) {
            return;
        }
        if (mcpSession != null) {
            confirmMcpReconnect(this::reconnectConfirmed);
        } else {
            reconnectConfirmed();
        }
    }

    private void reconnectConfirmed() {
        if (mcpShuttingDown || mcpDiscoveryInProgress) {
            return;
        }
        disconnectMcpSession();
        setMcpBusy(true);
        McpServerDialog dialog = chooserDialog(new McpServerDialog(owner, options == null ? null : options.mcp()));
        dialog.show();
        mcpStartup().discover().whenComplete((servers, error) -> Platform.runLater(() -> {
            if (!dialog.isShowing()) {
                return;
            }
            if (mcpShuttingDown) {
                dialog.close();
            } else if (error != null) {
                Throwable failure = unwrap(error);
                LOG.log(Level.WARNING, "MCP server discovery failed", failure);
                dialog.showFailure(reason(failure));
            } else if (servers.isEmpty()) {
                dialog.showNoServers();
            } else {
                dialog.showServers(servers);
            }
        }));
    }

    private McpServerDialog chooserDialog(McpServerDialog dialog) {
        dialog.setOnHidden(event -> Optional.ofNullable(dialog.getResult())
            .ifPresentOrElse(this::connectToChoice, this::finishMcpDiscovery));
        return dialog;
    }

    private void connectToChoice(McpServerDialog.Choice choice) {
        if (choice.url() != null) {
            connectToMcpUrl(choice.url());
        } else {
            connectToMcpServer(choice.server());
        }
    }

    void disconnectMcpSession() {
        if (mcpSession != null) {
            closeSession(mcpSession);
            mcpSession = null;
            mcpToolProvider = null;
        }
        mcpSession = null;
        mcpToolProvider = null;
        updateMcpConnectionStatus(null);
    }

    private void finishMcpDiscovery() {
        setMcpBusy(false);
    }

    /**
     * Marks MCP discovery/connection as in progress or settled; while in progress
     * the reconnect icon spins.
     */
    private void setMcpBusy(boolean busy) {
        mcpDiscoveryInProgress = busy;
        if (busy) {
            if (!mcpReconnectButton.getStyleClass().contains(MCP_CONNECTING_STYLE)) {
                mcpReconnectButton.getStyleClass().add(MCP_CONNECTING_STYLE);
            }
            if (mcpReconnectSpin == null) {
                mcpReconnectSpin = new RotateTransition(Duration.millis(900), mcpReconnectButton.getGraphic());
                mcpReconnectSpin.setByAngle(360);
                mcpReconnectSpin.setInterpolator(Interpolator.LINEAR);
                mcpReconnectSpin.setCycleCount(Animation.INDEFINITE);
            }
            mcpReconnectSpin.playFromStart();
        } else {
            mcpReconnectButton.getStyleClass().remove(MCP_CONNECTING_STYLE);
            if (mcpReconnectSpin != null) {
                mcpReconnectSpin.stop();
            }
            mcpReconnectButton.getGraphic().setRotate(0);
        }
    }

    private void confirmMcpReconnect(Runnable onConfirmed) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, null, ButtonType.OK, ButtonType.CANCEL);
        alert.setTitle("Reconnect to MCP server");
        alert.setHeaderText(null);
        alert.setContentText("Viber is already connected to the MCP server. Disconnect and connect again?");
        if (owner != null && owner.getScene() != null) {
            alert.initOwner(owner);
        }
        alert.setOnHidden(event -> {
            if (alert.getResult() == ButtonType.OK) {
                onConfirmed.run();
            }
        });
        alert.show();
    }

    private void chooseMcpServer(List<DiscoveredServer> servers) {
        McpServerDialog dialog = chooserDialog(new McpServerDialog(owner));
        dialog.showServers(servers);
        dialog.show();
    }

    private void connectToMcpServer(DiscoveredServer server) {
        connectToMcpServer(server.name(), URI.create(String.valueOf(server.endpoint())),
            mcpStartup().connect(server), failure -> {
        });
    }

    private void connectToMcpServer(
        String serverName,
        URI serverUrl,
        CompletableFuture<McpStartup.Connection> connecting,
        Consumer<Throwable> onConnectionFailure
    ) {
        connecting.whenComplete((connection, error) -> Platform.runLater(() -> {
            if (error != null) {
                Throwable failure = unwrap(error);
                LOG.log(Level.WARNING, "Could not connect to MCP server " + serverName, failure);
                finishMcpDiscovery();
                onConnectionFailure.accept(failure);
                return;
            }
            if (mcpShuttingDown) {
                closeSession(connection.session());
                finishMcpDiscovery();
                return;
            }
            McpSession connectedSession = connection.session();
            mcpSession = connectedSession;
            mcpServerUrl = serverUrl;
            mcpConnectionEstablished = true;
            mcpToolProvider = new McpToolProvider(
                connectedSession.toolProvider(),
                failure -> reportMcpServerLost(connectedSession, serverName, failure)
            );
            agentNeedsMcpRefresh = true;
            finishMcpDiscovery();
            updateMcpConnectionStatus(serverName);
            switch (connection.registrationStatus()) {
                case GRANTED -> {
                }
                case DENIED -> showMcpRegistrationWarning(
                    "UzzoMCP access denied",
                    "Viber is connected to " + serverName
                        + ", but the requested access was denied. Protected tools may return errors."
                );
                case MAVEN_UNSUPPORTED -> {
                    LOG.log(Level.WARNING, "MCP server " + serverName + " does not support Maven builds",
                        connection.registrationFailure());
                    showMcpRegistrationWarning(
                        "UzzoMCP registration failed",
                        "Viber is connected to " + serverName
                            + ", but registration failed: The server does not support mvn"
                    );
                }
                case FAILED -> {
                    Exception failure = connection.registrationFailure();
                    LOG.log(Level.WARNING, "Could not register Viber with MCP server " + serverName, failure);
                    String reason = failure.getMessage() == null
                        ? failure.getClass().getSimpleName()
                        : failure.getMessage();
                    showMcpRegistrationWarning(
                        "UzzoMCP registration failed",
                        "Viber is connected to " + serverName
                            + ", but registration failed: " + reason
                    );
                }
            }
        }));
    }

    private void showMcpRegistrationWarning(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        if (owner != null && owner.getScene() != null) {
            alert.initOwner(owner);
        }
        alert.show();
    }

    private void reportMcpServerLost(McpSession lostSession, String serverName, Throwable failure) {
        Platform.runLater(() -> {
            if (mcpSession != lostSession) {
                return;
            }
            LOG.log(Level.WARNING, "Lost connection to MCP server " + serverName, failure);
            mcpSession = null;
            mcpToolProvider = null;
            updateMcpConnectionStatus(null);
            CompletableFuture.runAsync(() -> closeSession(lostSession));

            String reason = failure.getMessage() == null
                ? failure.getClass().getSimpleName()
                : failure.getMessage();
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("MCP server connection lost");
            alert.setHeaderText(null);
            alert.setContentText("The MCP server connection was lost (" + serverName + "): " + reason);
            if (owner != null && owner.getScene() != null) {
                alert.initOwner(owner);
            }
            alert.show();
        });
    }

    private void closeSession(McpSession session) {
        try {
            session.close();
        } catch (Exception e) {
            LOG.log(Level.WARNING, "Could not close the MCP session", e);
        }
    }

    private String reason(Throwable failure) {
        return failure.getMessage() == null
            ? failure.getClass().getSimpleName()
            : failure.getMessage();
    }

    private Throwable unwrap(Throwable error) {
        return error instanceof CompletionException && error.getCause() != null
            ? error.getCause()
            : error;
    }

    public ScopeActor createScopeActor() {
        if (!hasApiKey()) {
            return null;
        }
        return new ScopeActor(
            chatModel(),
            new ViberGUIAskTools(this::human),
            mcpToolProvider == null ? fileSystemTools() : null,
            mcpToolProvider
        );
    }

    private StoryActor createStoryActor() {
        return new StoryActor(
            chatModel(),
            new ViberGUIAskTools(this::human),
            mcpToolProvider == null ? fileSystemTools() : null,
            mcpToolProvider
        );
    }

    /**
     * Creates a coding actor using the configured LLM connection and project tools.
     *
     * @return the configured coding actor
     * @throws IllegalStateException if no API key is configured
     */
    public CodingActor createCodingActor() {
        if (!hasApiKey()) {
            throw new IllegalStateException("An API key is required to initialize CodingActor");
        }
        return new CodingActor(
            chatModel(),
            new ViberGUIAskTools(this::human),
            mcpToolProvider == null ? fileSystemTools() : null,
            mcpToolProvider
        );
    }

    private LangChain4jActor createLangChain4jActor() {
        if (mcpToolProvider == null) {
            return new LangChain4jActor(chatModel(), defaultTools(), options.systemPrompt());
        }
        return new LangChain4jActor(
            chatModel(),
            List.of(),
            options.systemPrompt(),
            new ViberGUIAskTools(this::human),
            mcpToolProvider
        );
    }

    private boolean hasApiKey() {
        return options != null && options.key() != null && !options.key().isBlank();
    }

    private StreamingChatModel chatModel() {
        return ChatModels.openAi(options.endpoint(), options.key(), options.model());
    }

    private static FileSystemTools fileSystemTools() {
        try {
            return new FileSystemTools(Paths.get("."));
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize FileSystemTools", e);
        }
    }

    public static java.util.List<Tool> defaultTools() {
        return List.of(fileSystemTools());
    }

    // --------------------------------------------------------- private methods

    private void initializeRadialSelector() {
        radialHub = new Label(LABEL_HUB_NEUTRAL);
        radialHub.setId("radialHub");
        radialHub.getStyleClass().add("radial-hub");
        radialHub.setMouseTransparent(true);

        radialSlot.setPrefSize(RADIAL_SIZE, RADIAL_SIZE);
        radialSlot.setMinSize(RADIAL_SIZE, RADIAL_SIZE);
        radialSlot.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

        radialMenu = createRadialMenu();
        radialSlot.getChildren().setAll(radialMenu, radialHub);
        preselectExploreMode();
        updateHub();
    }

    private void preselectExploreMode() {
        radialMenu.items().stream()
            .filter(item -> item.actionPayload() == RadialMode.EXPLORE)
            .findFirst()
            .ifPresent(radialMenu::select);
        radialMode = RadialMode.EXPLORE;
    }

    private RadialMenu createRadialMenu() {
        final List<MenuItem<RadialMode>> items = List.of(
            new MenuItem<>("Scope", RadialMode.SCOPE),
            new MenuItem<>("Story", RadialMode.STORY),
            new MenuItem<>("Code", RadialMode.CODE),
            new MenuItem<>("Explore", RadialMode.EXPLORE)
        );
        RadialMenu menu = new RadialMenu(items,
            selected -> handleRadialSelection((RadialMode) selected.actionPayload()));
        menu.setId("radialMenu");
        menu.innerRadiusRatioProperty().bind(Bindings.createDoubleBinding(
            () -> menu.diameter() <= HUB_SIZE ? 0.0 : HUB_SIZE / menu.diameter(),
            menu.diameterProperty()));
        menu.getStylesheets().add(
            MainAppController.class.getResource("/ste/ai/viber/ui/viber.css").toExternalForm());
        menu.diameterProperty().bind(radialSlot.widthProperty());
        return menu;
    }

    private void handleRadialSelection(RadialMode mode) {
        radialMode = mode;
        if (mode == RadialMode.EXPLORE) {
            conversationManager.reset();
        }
        switch (mode) {
            case SCOPE -> switchToScopeActor();
            case STORY -> switchToStoryActor();
            case CODE -> switchToCodingActor();
            case EXPLORE -> switchToLangChain4jActor();
        }
        if (mode != RadialMode.EXPLORE) {
            selectCurrentChat();
        }

        if (matchesActiveActor(mode)) {
            updateHub();
        } else {
            javafx.application.Platform.runLater(() -> {
                resetRadialHighlight();
                updateHub();
            });
        }
    }

    private void onMenuActorSwitch(boolean activitySelection) {
        if (activitySelection) {
            selectCurrentChat();
        } else {
            conversationManager.reset();
        }
        resetRadialHighlight();
        updateHub();
    }

    private void startNewChat() {
        conversationManager.reset();
        conversation.newChat();
        javafx.application.Platform.runLater(prompt::requestFocus);
    }

    private void selectCurrentChat() {
        Chat selectedChat = conversation.selectedChat();
        if (selectedChat != null) {
            conversationManager.select(selectedChat);
        }
    }

    private void resetRadialHighlight() {
        radialMode = null;
        if (radialMenu != null) {
            radialMenu.diameterProperty().unbind();
        }
        radialMenu = createRadialMenu();
        radialSlot.getChildren().setAll(radialMenu, radialHub);
    }

    private void showRadialError(String message) {
        radialError = message;
        updateHub();
    }

    private void updateHub() {
        if (radialError != null) {
            radialHub.setText("!");
            if (!radialHub.getStyleClass().contains("radial-hub-error")) {
                radialHub.getStyleClass().add("radial-hub-error");
            }
            Tooltip tooltip = radialHub.getTooltip();
            if (tooltip == null) {
                radialHub.setTooltip(new Tooltip(radialError));
            } else {
                tooltip.setText(radialError);
            }
            return;
        }
        radialHub.getStyleClass().remove("radial-hub-error");
        radialHub.setTooltip(null);
    }

    private boolean matchesActiveActor(RadialMode mode) {
        return mode.actorType == currentActorType;
    }

    private void updateActorMenuSelection() {
        boolean isFX = currentActorType == ActorType.FX;
        boolean isLangChain4j = currentActorType == ActorType.LANGCHAIN4J;
        boolean isScope = currentActorType == ActorType.SCOPE;
        boolean isStory = currentActorType == ActorType.STORY;
        boolean isCoding = currentActorType == ActorType.CODING;

        fxActorItem.setSelected(isFX);
        langChain4jActorItem.setSelected(isLangChain4j);
        scopeAgentItem.setSelected(isScope);
        storyAgentItem.setSelected(isStory);
        codingActorItem.setSelected(isCoding);
    }

    private void switchToFXActor() {
        if (switching) return;
        switching = true;
        try {
            FXActor fxActor = new FXActor(conversationModel, conversation);
            fxActor.askToolConsumer(this::human);
            this.currentActor = fxActor;
            this.currentActorType = ActorType.FX;
            this.actorMemoryChat = null;
            this.agentNeedsMcpRefresh = false;
            updateActorMenuSelection();
            conversation.render(conversationModel);
            radialError = null;

            if (devModeWindow == null && owner != null && owner.isShowing()) {
                devModeWindow = new DevModeWindow(fxActor, conversationModel, owner, defaultTools(), conversationManager);
                devModeWindow.show();
            }
        } finally {
            switching = false;
        }
    }

    /** Switches to an LLM-backed actor, falling back to the manual actor when no key is configured. */
    private void switchTo(ActorType type, Supplier<? extends Actor> factory) {
        if (!hasApiKey()) {
            switchToFXActor();
            return;
        }
        if (switching) return;
        switching = true;
        try {
            final Actor actor;
            try {
                actor = factory.get();
            } catch (RuntimeException e) {
                LOG.log(Level.SEVERE, "Failed to initialize " + type.label(), e);
                showRadialError(type.label() + " unavailable: " + e.getMessage());
                return;
            }
            this.currentActor = actor;
            this.currentActorType = type;
            this.actorMemoryChat = conversation.selectedChat();
            this.agentNeedsMcpRefresh = false;
            updateActorMenuSelection();
            if (type == ActorType.LANGCHAIN4J) {
                conversation.render(actor.conversation());
            }
            radialError = null;
            closeDevModeWindow();
        } finally {
            switching = false;
        }
    }

    private void switchToLangChain4jActor() {
        switchTo(ActorType.LANGCHAIN4J, this::createLangChain4jActor);
    }

    private void switchToScopeActor() {
        switchTo(ActorType.SCOPE, this::createScopeActor);
    }

    private void switchToStoryActor() {
        switchTo(ActorType.STORY, this::createStoryActor);
    }

    private void switchToCodingActor() {
        if (switching) return;
        switching = true;
        try {
            CodingActor actor;
            try {
                actor = createCodingActor();
            } catch (RuntimeException e) {
                LOG.log(Level.SEVERE, "Failed to initialize CodingActor", e);
                showRadialError("Coding phase unavailable: " + e.getMessage());
                updateActorMenuSelection();
                return;
            }

            this.currentActor = actor;
            this.currentActorType = ActorType.CODING;
            this.actorMemoryChat = conversation.selectedChat();
            this.agentNeedsMcpRefresh = false;
            radialError = null;
            updateActorMenuSelection();
            closeDevModeWindow();
        } finally {
            switching = false;
        }
    }

    private void closeDevModeWindow() {
        if (devModeWindow != null) {
            devModeWindow.hide();
            devModeWindow = null;
        }
    }

    private void handleSend() {
        String text = prompt.getText().trim();
        if (text.isBlank() || conversation.selectedChatLoadingProperty().get()) {
            return;
        }

        promptHistory.add(text);

        // Keep working on the same chat until it is archived
        if (isActivityActor(currentActorType)) {
            selectCurrentChat();
        }
        if (mcpConnectionEstablished && mcpSession == null) {
            final ConversationManager.Turn turn = conversationManager.prompt(text);
            final Chat chat = turn.chat();
            if (turn.newChat()) {
                conversation.render(chat);
            } else {
                conversation.render(chat, turn.prompt());
            }
            ErrorMessage disconnected = new ErrorMessage(
                "MCP server is disconnected. Reconnect before sending prompts.",
                null
            );
            chat.addMessage(disconnected);
            conversation.render(chat, disconnected);
            prompt.clear();
            prompt.requestFocus();
            return;
        }
        if (!refreshAgentForMcpConnection()) {
            return;
        }
        if (!prepareAgentForChat(conversation.selectedChat())) {
            return;
        }
        final ConversationManager.Turn turn = conversationManager.prompt(text);
        final Chat chat = turn.chat();
        if (currentActor instanceof AgentActorBase) {
            actorMemoryChat = chat;
        }
        if (turn.newChat()) {
            conversation.render(chat);
        } else {
            conversation.render(chat, turn.prompt());
        }
        conversation.communicating(chat, true);
        final Thread chatThread;
        if (currentActor instanceof FXActor fxActor) {
            // the manual actor answers later, from the dev mode window
            fxActor.communicationEndHandler(c -> {
                conversation.communicating(c, false);
                closeStopConfirmationDialogFor(c);
                maybePlaySoundAfterRoundTrip(c);
            });
            chatThread = new Thread(() -> fxActor.chat(chat, msg -> conversation.render(chat, msg)));
        } else {
            chatThread = new Thread(() -> {
                try {
                    currentActor.chat(chat, msg -> conversation.render(chat, msg));
                } finally {
                    conversation.communicating(chat, false);
                    closeStopConfirmationDialogFor(chat);
                    maybePlaySoundAfterRoundTrip(chat);
                }
            });
        }
        chatThread.setDaemon(true);
        chatThread.start();
        prompt.clear();
        prompt.requestFocus();
    }

    public boolean isStoryPhaseActive() {
        return currentActorType == ActorType.STORY;
    }

    /**
     * Returns whether CodingActor is the active actor.
     *
     * @return true when the coding phase is active
     */
    public boolean isCodingPhaseActive() {
        return currentActorType == ActorType.CODING;
    }

    private boolean isActivityActor(ActorType actorType) {
        return actorType == ActorType.SCOPE
            || actorType == ActorType.STORY
            || actorType == ActorType.CODING;
    }

    private boolean prepareAgentForChat(Chat chat) {
        if (!(currentActor instanceof AgentActorBase agentActor)) {
            return true;
        }
        if (actorMemoryChat == chat) {
            return true;
        }
        if (actorMemoryChat == null && agentActor.conversation().chats().isEmpty()) {
            actorMemoryChat = chat;
            return true;
        }

        try {
            currentActor = createAgentActor(currentActorType);
            actorMemoryChat = chat;
            radialError = null;
            updateHub();
            return true;
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Failed to reset " + currentActorType.label() + " for a new chat", e);
            showRadialError(currentActorType.label() + " unavailable: " + e.getMessage());
            return false;
        }
    }

    private boolean refreshAgentForMcpConnection() {
        if (!agentNeedsMcpRefresh) {
            return true;
        }
        if (!(currentActor instanceof AgentActorBase)) {
            agentNeedsMcpRefresh = false;
            return true;
        }
        try {
            Actor refreshedActor = createAgentActor(currentActorType);
            currentActor = refreshedActor;
            actorMemoryChat = null;
            agentNeedsMcpRefresh = false;
            radialError = null;
            updateHub();
            return true;
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Failed to refresh " + currentActorType.label() + " with MCP tools", e);
            showRadialError(currentActorType.label() + " unavailable: " + e.getMessage());
            return false;
        }
    }

    private Actor createAgentActor(ActorType actorType) {
        return switch (actorType) {
            case LANGCHAIN4J -> createLangChain4jActor();
            case SCOPE -> createScopeActor();
            case STORY -> createStoryActor();
            case CODING -> createCodingActor();
            case FX -> throw new IllegalStateException("FXActor does not use agent memory");
        };
    }

    void human(final Node node) {  // TODO refactor into a component in pace of a Node
        // Insert the tool pane above the prompt; replace any pane already shown.
        if (inputArea.getChildren().size() > 1 && inputArea.getChildren().get(0) instanceof QuestionsPane) {
            inputArea.getChildren().set(0, node);
        } else {
            inputArea.getChildren().add(0, node);
        }
    }

    // --------------------------------------------- Escape / stop confirmation

    /**
     * Handles an Escape key press from either the prompt or the chat content.
     * If the selected chat is communicating, shows a stop confirmation dialog.
     * Does nothing if no chat is communicating.
     */
    void handleEscapeStopRequest() {
        final Chat selected = conversation.selectedChat();
        if (selected == null
            || !conversation.isCommunicating(selected)
            || !(currentActor instanceof CancellableActor cancellable)) {
            return;
        }
        showStopConfirmationDialog(selected, cancellable);
    }

    /**
     * Shows a compact modal dialog asking the user to confirm stopping the selected chat.
     *
     * @param chat the chat to stop on confirmation
     * @param cancellable the actor that owns the interaction
     */
    private void showStopConfirmationDialog(Chat chat, CancellableActor cancellable) {
        final ButtonType stopButton = new ButtonType("stop conversation", ButtonBar.ButtonData.OK_DONE);
        final ButtonType neverMindButton = new ButtonType("never mind", ButtonBar.ButtonData.CANCEL_CLOSE);

         final Alert alert = new Alert(Alert.AlertType.NONE);
         alert.setTitle("Stop Conversation");
         alert.setHeaderText(null);
         alert.getDialogPane().getStyleClass().add("dialog-pane");

        // Create custom content with viber icon and message
        javafx.scene.image.Image viberIcon = new javafx.scene.image.Image(
            getClass().getResource("/images/viber-logo-64x32.png").toExternalForm());
        ImageView iconView = new ImageView(viberIcon);
        iconView.setFitWidth(64);
        iconView.setFitHeight(64);
        iconView.setPreserveRatio(true);

        Label messageLabel = new Label("Stop the current chat?");
        messageLabel.setWrapText(true);
        messageLabel.getStyleClass().add("dialog-message");

        VBox content = new VBox(16, iconView, messageLabel);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(24));
        alert.getDialogPane().setContent(content);

        alert.getButtonTypes().setAll(stopButton, neverMindButton);
        alert.initStyle(StageStyle.UNDECORATED);
        alert.initModality(Modality.WINDOW_MODAL);
        if (owner != null) {
            alert.initOwner(owner);
        }

        // Make "stop conversation" the default button (focused by default)
        Button stopButtonNode = (Button) alert.getDialogPane().lookupButton(stopButton);
        stopButtonNode.setDefaultButton(true);

        // Handle ESC to close without side effects
        alert.getDialogPane().addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                alert.setResult(neverMindButton);
                alert.close();
                event.consume();
            }
        });

        // Track this dialog to auto-close if process ends earlier
        stopConfirmationDialog = alert;
        currentStopChat = chat;

        alert.setOnHidden(event -> {
            stopConfirmationDialog = null;
            currentStopChat = null;
            if (stopButton.equals(alert.getResult())) {
                if (cancellable.cancel(chat)) {
                    conversation.communicating(chat, false);
                }
            }
        });
        alert.show();
    }

    /**
     * Closes the stop confirmation dialog if it's open for the given chat.
     * This is called when the chat communication ends naturally (without user intervention).
     *
     * @param chat the chat to check
     */
    private void closeStopConfirmationDialogFor(Chat chat) {
        if (stopConfirmationDialog != null && currentStopChat == chat) {
            Platform.runLater(() -> {
                if (stopConfirmationDialog != null && currentStopChat == chat) {
                    stopConfirmationDialog.setResult(ButtonType.CANCEL);
                    stopConfirmationDialog.close();
                }
            });
        }
    }

    private void updateAskToolLayout() {
        QuestionsPane questionsPane = inputArea.getChildren().stream()
            .filter(QuestionsPane.class::isInstance)
            .map(QuestionsPane.class::cast)
            .findFirst()
            .orElse(null);

        if (questionsPane == null) {
            VBox.setVgrow(promptRow, Priority.ALWAYS);
            prompt.setMinHeight(Region.USE_COMPUTED_SIZE);
            prompt.setPrefHeight(Region.USE_COMPUTED_SIZE);
            prompt.setMaxHeight(Double.MAX_VALUE);
            return;
        }

        VBox.setVgrow(promptRow, Priority.NEVER);
        prompt.setMinHeight(ASK_TOOL_PROMPT_HEIGHT);
        prompt.setPrefHeight(ASK_TOOL_PROMPT_HEIGHT);
        prompt.setMaxHeight(ASK_TOOL_PROMPT_HEIGHT);
        VBox.setVgrow(questionsPane, Priority.ALWAYS);
    }

    private enum RadialMode {
        SCOPE("Scope", ActorType.SCOPE),
        STORY("Story", ActorType.STORY),
        CODE("Code", ActorType.CODING),
        EXPLORE("Explore", ActorType.LANGCHAIN4J);

        private final String label;
        private final ActorType actorType;

        RadialMode(String label, ActorType actorType) {
            this.label = label;
            this.actorType = actorType;
        }
    }
}
