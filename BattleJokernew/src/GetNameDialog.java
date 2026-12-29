import javafx.event.Event;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Startup dialog: player name + server IP + server port.
 */
public class GetNameDialog {
    @FXML
    TextField nameField;

    @FXML
    TextField ipField;

    @FXML
    TextField portField;

    @FXML
    Button goButton;

    Stage stage;
    String playername;

    public GetNameDialog() throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("getNameUI.fxml"));
        loader.setController(this);
        Parent root = loader.load();
        Scene scene = new Scene(root);

        stage = new Stage();
        stage.setScene(scene);
        stage.setTitle("Battle Joker");
        stage.setMinWidth(scene.getWidth());
        stage.setMinHeight(scene.getHeight());

        goButton.setOnMouseClicked(this::OnButtonClick);
        stage.setOnCloseRequest(event -> playername = null);

        stage.showAndWait();
    }

    @FXML
    void OnButtonClick(Event event) {
        playername = nameField.getText().trim();
        if (playername.length() > 0)
            stage.close();
    }

    public String getPlayername() {
        return playername;
    }

    public String getIp() {
        String ip = ipField.getText().trim();
        if (ip.length() == 0) ip = "127.0.0.1";
        return ip;
    }

    public int getPort() {
        int port = 15556;
        try {
            port = Integer.parseInt(portField.getText().trim());
        } catch (Exception ex) {
            // If the input is invalid, use the default port
        }
        return port;
    }
}
