package ste.ai.viber.cli;

import java.util.List;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Window;
import javafx.util.StringConverter;
import ste.uzzo.mcp.client.DiscoveredServer;

/**
 * Lets the user choose a UzzoMCP server. The dialog can be shown while discovery
 * is still running: it then shows a progress indicator and enables the choice
 * once the servers are known.
 */
class McpServerDialog extends Dialog<DiscoveredServer> {

    static final String SEARCHING_TEXT = "Looking for UzzoMCP servers...";
    static final String NO_SERVERS_TEXT = "No UzzoMCP servers found";

    private final ComboBox<DiscoveredServer> serverChoices = new ComboBox<>();
    private final ProgressIndicator progress = new ProgressIndicator();
    private final Label status = new Label(SEARCHING_TEXT);

    /**
     * Creates the dialog in the searching state.
     *
     * @param owner the owner window, or null
     */
    McpServerDialog(Window owner) {
        setTitle("Connect to UzzoMCP");
        setHeaderText("Choose an MCP server for this Viber session");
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

        progress.setId("mcpDiscoveryProgress");
        progress.setPrefSize(16, 16);
        status.setId("mcpDiscoveryStatus");

        HBox choiceRow = new HBox(8, new Label("Server:"), serverChoices);
        choiceRow.setAlignment(Pos.CENTER_LEFT);
        HBox statusRow = new HBox(8, progress, status);
        statusRow.setAlignment(Pos.CENTER_LEFT);
        VBox content = new VBox(10, choiceRow, statusRow);
        content.setPadding(new Insets(10, 0, 0, 0));

        getDialogPane().setContent(content);
        getDialogPane().getStylesheets().add(
            McpServerDialog.class.getResource("/ste/ai/viber/ui/viber.css").toExternalForm());
        getDialogPane().getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);
        setResultConverter(button -> button == ButtonType.OK ? serverChoices.getValue() : null);

        serverChoices.setDisable(true);
        okButton().setDisable(true);
    }

    /**
     * Shows the discovered servers and enables the choice, with the first one selected.
     *
     * @param servers the discovered servers, not empty
     */
    void showServers(List<DiscoveredServer> servers) {
        serverChoices.getItems().setAll(servers);
        serverChoices.getSelectionModel().selectFirst();
        serverChoices.setDisable(false);
        okButton().setDisable(false);
        hide(progress);
        hide(status);
    }

    /**
     * Tells the user that no server was found; only Cancel remains.
     */
    void showNoServers() {
        showMessage(NO_SERVERS_TEXT);
    }

    /**
     * Tells the user that discovery failed; only Cancel remains.
     *
     * @param reason the failure reason
     */
    void showFailure(String reason) {
        showMessage("Could not look for UzzoMCP servers: " + reason);
    }

    private void showMessage(String message) {
        hide(progress);
        status.setText(message);
        getDialogPane().getButtonTypes().setAll(ButtonType.CANCEL);
    }

    private Node okButton() {
        return getDialogPane().lookupButton(ButtonType.OK);
    }

    private static void hide(Node node) {
        node.setVisible(false);
        node.setManaged(false);
    }
}
