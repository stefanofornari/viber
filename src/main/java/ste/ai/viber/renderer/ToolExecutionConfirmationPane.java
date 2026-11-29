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

package ste.ai.viber.renderer;

import dev.langchain4j.agent.tool.ToolExecutionRequest;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;
import java.util.ResourceBundle;
import ste.lazyjava.safe.Safe;

public class ToolExecutionConfirmationPane extends VBox implements Initializable, Safe {

    @FXML
    private ToolInvocationPane headerPane;

    @FXML
    private Label confirmationLabel;

    @FXML
    private Button acceptButton;

    @FXML
    private Button rejectButton;

    public ToolExecutionConfirmationPane() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("ToolExecutionConfirmationPane.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        setVisible(false);

        acceptButton.setOnAction((e) -> {
            close(true);
        });

        rejectButton.setOnAction((e) -> {
            close(false);
        });
    }

    public void showMessage(final ToolExecutionRequest execution) {
        requireNonNull(execution, "execution");
        headerPane.toolInvocation(execution);
        confirmationLabel.setText(String.format(confirmationLabel.getText(), execution.name()));
        setVisible(true);
    }

    private void close(final boolean accepted) {
        fireEvent(new ToolConfirmationEvent(accepted));
        setVisible(false);
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
    }
}
