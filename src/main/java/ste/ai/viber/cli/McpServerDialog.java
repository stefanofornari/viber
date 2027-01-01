package ste.ai.viber.cli;

import java.net.URI;
import java.util.List;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Window;
import javafx.util.StringConverter;
import ste.ai.viber.cli.command.McpUrlConverter;
import ste.uzzo.mcp.client.DiscoveredServer;

/**
 * Lets the user choose a UzzoMCP server: one of the discovered servers or, when the
 * dialog is created with the URL option, a fixed URL. The dialog can be shown while
 * discovery is still running: it then shows a progress indicator and enables the
 * discovered servers once they are known; the URL can be used meanwhile.
 */
class McpServerDialog extends Dialog<McpServerDialog.Choice> {

    /**
     * What the user chose: either a discovered server or a URL.
     *
     * @param server the discovered server, or null if a URL was chosen
     * @param url the URL, or null if a discovered server was chosen
     */
    record Choice(DiscoveredServer server, URI url) {
    }

    static final String HEADER_TEXT = "Choose an MCP server for this Viber session";
    static final String SEARCHING_TEXT = "Looking for UzzoMCP servers...";
    static final String NO_SERVERS_TEXT = "No UzzoMCP servers found";
    static final String INVALID_URL_TEXT = "Enter a full http or https URL, e.g. http://localhost:8990/mcp";

    private static final String DANGER = "danger";
    private static final double DIALOG_MIN_WIDTH = 560;
    private static final double FIELD_MIN_WIDTH = 380;
    private static final int URL_COLUMNS = 32;

    private final McpUrlConverter urlConverter = new McpUrlConverter();
    private final boolean urlOption;
    private final ComboBox<DiscoveredServer> serverChoices = new ComboBox<>();
    private final ProgressIndicator progress = new ProgressIndicator();
    private final Label status = new Label(SEARCHING_TEXT);
    private final ToggleGroup source = new ToggleGroup();
    private final RadioButton discoveredSource = new RadioButton("Discovered");
    private final RadioButton urlSource = new RadioButton("URL");
    private final TextField urlField = new TextField();
    private final Label urlError = new Label(INVALID_URL_TEXT);
    private boolean serversReady;

    /**
     * Creates the dialog, in the searching state, with discovered servers only.
     *
     * @param owner the owner window, or null
     */
    McpServerDialog(Window owner) {
        this(owner, false, null);
    }

    /**
     * Creates the dialog, in the searching state, with the discovered servers and a URL option.
     *
     * @param owner the owner window, or null
     * @param defaultUrl the URL to fill in and select, or null to start with the discovered servers
     */
    McpServerDialog(Window owner, URI defaultUrl) {
        this(owner, true, defaultUrl);
    }

    private McpServerDialog(Window owner, boolean urlOption, URI defaultUrl) {
        this.urlOption = urlOption;
        setTitle("Connect to UzzoMCP");
        setHeaderText(HEADER_TEXT);
        initModality(Modality.NONE);
        if (owner != null && owner.getScene() != null) {
            initOwner(owner);
        }

        serverChoices.setId("mcpServerChoices");
        serverChoices.setMaxWidth(Double.MAX_VALUE);
        serverChoices.setConverter(new StringConverter<>() {
            @Override
            public String toString(DiscoveredServer server) {
                return server == null ? "" : server.name() + " (" + server.endpoint() + ")";
            }

            @Override
            public DiscoveredServer fromString(String text) {
                return null;
            }
        });
        HBox.setHgrow(serverChoices, Priority.ALWAYS);
        serverChoices.valueProperty().addListener((o, was, now) -> refresh());

        progress.setId("mcpDiscoveryProgress");
        progress.setPrefSize(16, 16);
        status.setId("mcpDiscoveryStatus");

        HBox statusRow = new HBox(8, progress, status);
        statusRow.setAlignment(Pos.CENTER_LEFT);

        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        ColumnConstraints labels = new ColumnConstraints();
        labels.setMinWidth(Region.USE_PREF_SIZE);
        ColumnConstraints fields = new ColumnConstraints();
        fields.setHgrow(Priority.ALWAYS);
        fields.setMinWidth(FIELD_MIN_WIDTH);
        form.getColumnConstraints().setAll(labels, fields);
        urlField.setPrefColumnCount(URL_COLUMNS);
        GridPane.setHgrow(serverChoices, Priority.ALWAYS);
        GridPane.setHgrow(urlField, Priority.ALWAYS);
        if (urlOption) {
            discoveredSource.setId("mcpSourceDiscovered");
            discoveredSource.setToggleGroup(source);
            urlSource.setId("mcpSourceUrl");
            urlSource.setToggleGroup(source);
            urlField.setId("mcpUrlField");
            urlError.setId("mcpUrlError");
            urlError.getStyleClass().add(DANGER);
            urlError.setStyle("-fx-text-fill: -color-danger-fg;");
            hide(urlError);
            form.add(discoveredSource, 0, 0);
            form.add(serverChoices, 1, 0);
            form.add(statusRow, 1, 1);
            form.add(urlSource, 0, 2);
            form.add(urlField, 1, 2);
            form.add(urlError, 1, 3);
            source.selectedToggleProperty().addListener((o, was, now) -> refresh());
            urlField.textProperty().addListener((o, was, now) -> refresh());
            if (defaultUrl != null) {
                urlField.setText(defaultUrl.toString());
                urlSource.setSelected(true);
            } else {
                discoveredSource.setSelected(true);
            }
        } else {
            form.add(new Label("Server:"), 0, 0);
            form.add(serverChoices, 1, 0);
            form.add(statusRow, 1, 1);
        }
        VBox content = new VBox(10, form);
        content.setPadding(new Insets(12, 16, 8, 16));

        getDialogPane().setContent(content);
        getDialogPane().setMinWidth(DIALOG_MIN_WIDTH);
        getDialogPane().setPrefWidth(DIALOG_MIN_WIDTH);
        getDialogPane().getStylesheets().add(
            McpServerDialog.class.getResource("/ste/ai/viber/ui/viber.css").toExternalForm());
        getDialogPane().getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);
        ((javafx.scene.control.Button) okButton()).setText("Connect");
        setResultConverter(button -> button == ButtonType.OK ? choice() : null);

        refresh();
    }

    /**
     * Shows the discovered servers and enables the choice, with the first one selected.
     *
     * @param servers the discovered servers, not empty
     */
    void showServers(List<DiscoveredServer> servers) {
        serverChoices.getItems().setAll(servers);
        serverChoices.getSelectionModel().selectFirst();
        serversReady = true;
        hide(progress);
        hide(status);
        refresh();
    }

    /**
     * Tells the user that no server was found; with the URL option the user is invited to
     * enter a URL, otherwise only Cancel remains.
     */
    void showNoServers() {
        showMessage(NO_SERVERS_TEXT);
    }

    /**
     * Tells the user that discovery failed; with the URL option the user is invited to
     * enter a URL, otherwise only Cancel remains.
     *
     * @param reason the failure reason
     */
    void showFailure(String reason) {
        showMessage("Could not look for UzzoMCP servers: " + reason);
    }

    private void showMessage(String message) {
        hide(progress);
        if (urlOption) {
            status.setText(message + ". Enter a URL instead.");
            urlSource.setSelected(true);
            refresh();
        } else {
            status.setText(message);
            getDialogPane().getButtonTypes().setAll(ButtonType.CANCEL);
        }
    }

    private boolean urlMode() {
        return urlOption && urlSource.isSelected();
    }

    private URI parsedUrl() {
        try {
            return urlConverter.convert(urlField.getText().trim());
        } catch (picocli.CommandLine.TypeConversionException e) {
            return null;
        }
    }

    private Choice choice() {
        return urlMode()
            ? new Choice(null, parsedUrl())
            : new Choice(serverChoices.getValue(), null);
    }

    private void refresh() {
        boolean urlMode = urlMode();
        boolean valid = parsedUrl() != null;
        boolean blank = urlField.getText().isBlank();
        serverChoices.setDisable(urlMode || !serversReady);
        urlField.setDisable(urlOption && !urlMode);
        boolean flagged = urlMode && !blank && !valid;
        urlField.getStyleClass().remove(DANGER);
        if (flagged) {
            urlField.getStyleClass().add(DANGER);
        }
        urlError.setVisible(flagged);
        urlError.setManaged(flagged);
        Node ok = okButton();
        if (ok != null) {
            ok.setDisable(urlMode ? !valid : !(serversReady && serverChoices.getValue() != null));
        }
    }

    private Node okButton() {
        return getDialogPane().lookupButton(ButtonType.OK);
    }

    private static void hide(Node node) {
        node.setVisible(false);
        node.setManaged(false);
    }
}
