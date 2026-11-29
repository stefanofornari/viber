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
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;
import java.util.ResourceBundle;
import org.apache.commons.lang3.StringUtils;
import ste.lazyjava.safe.Safe;

public class ToolExecutionPane extends VBox implements Initializable, Safe {

    @FXML
    private ToolInvocationPane toolInvocationPane;

    @FXML
    private ScrollPane resultScrollPane;

    @FXML
    private TextArea resultTextArea;

    public ToolExecutionPane(final ToolExecutionRequest execution, final String result) {
        requireNonNull(execution, "execution");

        FXMLLoader loader = new FXMLLoader(getClass().getResource("ToolExecutionPane.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        toolInvocationPane.toolInvocation(execution);
        resultTextArea.setText(StringUtils.defaultIfBlank(result, "result"));
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
    }
}
