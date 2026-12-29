import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.InetAddress;
import java.net.MulticastSocket;
import java.nio.charset.StandardCharsets;

public class MulticastScoreboard extends Application {

    private MulticastSocket socket;
    private AnimationTimer refreshTimer;

    // Both threads use the same lock when reading or writing shared data.
    private final Object dataLock = new Object();
    private String latestMessage =
            "Waiting for historical Top 10...";

    private String connectionStatus =
            "Waiting for multicast data...";

    private long lastReceivedTime = 0;

    @Override
    public void start(Stage stage) {
        Label title = new Label("Battle Joker - Historical Top 10");
        title.setStyle("-fx-font-size: 20px; -fx-padding: 10px;");

        TextArea scoreArea = new TextArea();
        scoreArea.setEditable(false);
        scoreArea.setWrapText(false);
        scoreArea.setStyle(
                "-fx-font-family: 'Monospaced'; -fx-font-size: 14px;"
        );
        synchronized (dataLock) {
            scoreArea.setText(latestMessage);
        }

        Label statusLabel = new Label();
        synchronized (dataLock) {
            statusLabel.setText(connectionStatus);
        }
        statusLabel.setStyle("-fx-padding: 10px;");

        BorderPane root = new BorderPane();
        root.setTop(title);
        root.setCenter(scoreArea);
        root.setBottom(statusLabel);

        stage.setTitle("Multicast Scoreboard");
        stage.setScene(new Scene(root, 850, 450));
        stage.show();

        // Refresh the display about once per second
        refreshTimer = new AnimationTimer() {
            private long previousUpdate = 0;

            @Override
            public void handle(long now) {
                if (now - previousUpdate < 1_000_000_000L) {
                    return;
                }

                previousUpdate = now;

                String message;
                String status;
                long receivedTime;
                synchronized (dataLock) {
                    message = latestMessage;
                    status = connectionStatus;
                    receivedTime = lastReceivedTime;
                }

                if (!message.equals(scoreArea.getText())) {
                    scoreArea.setText(message);
                }



                if (receivedTime == 0) {
                    statusLabel.setText(status);
                } else {
                    long seconds =
                            (System.currentTimeMillis()
                                    - receivedTime) / 1000;

                    statusLabel.setText(
                            status
                                    + " | Last received "
                                    + seconds + " second(s) ago"
                    );
                }
            }
        };

        refreshTimer.start();

        try {
            socket = new MulticastSocket(15557);
            socket.joinGroup(
                    InetAddress.getByName("239.255.10.10")
            );

            Thread receiverThread =
                    new Thread(() -> receiveScores());

            receiverThread.setDaemon(true);
            receiverThread.start();

        } catch (IOException ex) {
            synchronized (dataLock) {
                connectionStatus = "Cannot start receiver: " + ex.getMessage();
            }

            if (socket != null) {
                socket.close();
            }
        }
    }

    private void receiveScores() {
        try {
            while (!socket.isClosed()) {
                byte[] buffer = new byte[4096];

                DatagramPacket packet =
                        new DatagramPacket(buffer, buffer.length);

                socket.receive(packet);

                String message = new String(
                        packet.getData(),
                        packet.getOffset(),
                        packet.getLength(),
                        StandardCharsets.UTF_8
                );

                synchronized (dataLock) {
                    latestMessage = message;
                    lastReceivedTime = System.currentTimeMillis();
                    connectionStatus = "Multicast data received";
                }
            }

        } catch (IOException ex) {
            if (!socket.isClosed()) {
                synchronized (dataLock) {
                    connectionStatus = "Receive failed: " + ex.getMessage();
                }
            }
        }
    }

    @Override
    public void stop() {
        if (refreshTimer != null) {
            refreshTimer.stop();
        }

        if (socket != null) {
            socket.close();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}