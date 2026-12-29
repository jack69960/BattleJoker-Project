import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;

public class BattleJoker extends Application {
    public static Client client;

    public static void endprogram() {
        client.disconnect();
        System.exit(0);
    }

    @Override
    public void start(Stage primaryStage) {
        try {
            // 1. Show the dialog first: player name, server IP, server port
            GetNameDialog dialog = new GetNameDialog();
            String username = dialog.getPlayername();
            if (username == null || username.length() == 0) {
                Platform.exit();
                return;
            }

            // 2. Open the game window
            GameWindow win = new GameWindow(primaryStage);
            win.setName(username);

            // 3. Connect to the server
            client = new Client(dialog.getIp(), dialog.getPort());
            client.connect();
            startReceiver();

            // 4. Tell the server my name; the server puts me into a game
            client.sendName(username);

        } catch (Exception ex) {
            ex.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Battle Joker");
            alert.setHeaderText("Cannot connect to the server");
            alert.setContentText(ex.toString());
            alert.showAndWait();
            Platform.exit();
        }
    }

    public static void main(String[] args) {
        System.setErr(new FilteredStream(System.err));  // hide JavaFX version warnings
        launch();
    }

    /** Background thread: keeps receiving the latest board and game state from the server */
    private static void startReceiver() {
        Thread receiver = new Thread(() -> {
            try {
                while (true)
                    client.receive();
            } catch (IOException e) {
                System.out.println("Disconnected from server");
            }
        }, "server-receiver");
        receiver.setDaemon(true);
        receiver.start();
    }

    static class FilteredStream extends PrintStream {

        public FilteredStream(OutputStream out) {
            super(out);
        }

        @Override
        public void println(String x) {
            if (x != null && !x.contains("SLF4J: "))
                super.println(x);
        }

        @Override
        public void print(String x) {
            if (x != null && !x.contains("WARNING: Loading FXML document with JavaFX API of version 18"))
                super.print(x);
        }
    }
}
