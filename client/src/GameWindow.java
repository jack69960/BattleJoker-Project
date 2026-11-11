import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyDoubleProperty;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;

public class GameWindow {
    @FXML
    MenuBar menuBar;

    @FXML
    MenuItem mnuStart;

    @FXML
    MenuItem mnuTop10;

    @FXML
    Label nameLabel;

    @FXML
    Label scoreLabel;

    @FXML
    Label levelLabel;

    @FXML
    Label comboLabel;

    @FXML
    Label moveCountLabel;

    @FXML
    Label turnLabel;

    @FXML
    Label statusLabel;

    @FXML
    TextArea chatArea;

    @FXML
    TextField chatField;

    @FXML
    Button chatButton;

    @FXML
    Pane boardPane;

    @FXML
    Canvas canvas;

    Stage stage;
    AnimationTimer animationTimer;
    boolean scoreboardShown = false;
    String lastChatLog = "";

    final String imagePath = "images/";
    final String[] symbols = {"bg", "A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K", "Joker"};
    final Image[] images = new Image[symbols.length];
    final GameEngine gameEngine = GameEngine.getInstance();

    public GameWindow(Stage stage) throws IOException {
        loadImages();

        FXMLLoader loader = new FXMLLoader(getClass().getResource("mainUI.fxml"));
        loader.setController(this);
        Parent root = loader.load();
        Scene scene = new Scene(root);

        this.stage = stage;

        stage.setScene(scene);
        stage.setTitle("Battle Joker");
        stage.setMinWidth(scene.getWidth());
        stage.setMinHeight(scene.getHeight());

        stage.widthProperty().addListener(w -> onWidthChangedWindow(((ReadOnlyDoubleProperty) w).getValue()));
        stage.heightProperty().addListener(h -> onHeightChangedWindow(((ReadOnlyDoubleProperty) h).getValue()));
        stage.setOnCloseRequest(event -> quit());

        // Menu: start the game / show the top 10
        mnuStart.setOnAction(event -> startGame());
        mnuTop10.setOnAction(event -> showTop10());

        // Chat box: press Enter or click Send
        chatButton.setOnAction(event -> sendChat());
        chatField.setOnAction(event -> sendChat());

        stage.show();
        initCanvas();

        // When coming back from the scoreboard or a dialog,
        // give the keyboard focus to the board again
        stage.focusedProperty().addListener((obs, oldValue, newValue) -> {
            if (newValue) canvas.requestFocus();
        });

        gameStart();
    }

    private void gameStart() {
        animationTimer.start();
    }

    private void loadImages() throws IOException {
        for (int i = 0; i < symbols.length; i++)
            images[i] = new Image(Files.newInputStream(Paths.get(imagePath + symbols[i] + ".png")));
    }

    private void startGame() {
        try {
            BattleJoker.client.sendStart();
        } catch (IOException ex) {
            System.out.println("disconnected");
        }
    }

    private void showTop10() {
        try {
            BattleJoker.client.requestTop10();
        } catch (IOException ex) {
            System.out.println("disconnected");
        }
    }

    private void sendChat() {
        String text = chatField.getText().trim();
        if (text.length() == 0) return;
        try {
            BattleJoker.client.sendChat(text);
            chatField.clear();
        } catch (IOException ex) {
            System.out.println("disconnected");
        }
    }

    private void initCanvas() {
        canvas.setFocusTraversable(true);

        // Arrow keys: send the direction to the server, which moves and merges the cards
        canvas.setOnKeyPressed(event -> {
            String key = event.getCode().toString();
            if (key.equals(GameEngine.UP) || key.equals(GameEngine.DOWN)
                    || key.equals(GameEngine.LEFT) || key.equals(GameEngine.RIGHT)) {
                try {
                    BattleJoker.client.sendCommand(key);
                } catch (IOException ex) {
                    System.out.println("disconnected");
                    System.exit(-1);
                }
            }
        });

        animationTimer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                render();

                if (gameEngine.isGameOver() && !scoreboardShown) {
                    scoreboardShown = true;
                    Platform.runLater(() -> {
                        try {
                            ArrayList<String> lines;
                            synchronized (Client.lastScoreLines) {
                                lines = new ArrayList<String>(Client.lastScoreLines);
                            }
                            new ScoreboardWindow("Last Game Scores", lines);
                        } catch (IOException ex) {
                            ex.printStackTrace();
                        }
                        gameEngine.setGameOver(false);
                        scoreboardShown = false;
                    });
                }
            }
        };

        canvas.requestFocus();
    }

    private void render() {
        double w = canvas.getWidth();
        double h = canvas.getHeight();

        double sceneSize = Math.min(w, h);
        double blockSize = sceneSize / GameEngine.SIZE;
        double padding = blockSize * .05;
        double startX = (w - sceneSize) / 2;
        double startY = (h - sceneSize) / 2;
        double cardSize = blockSize - (padding * 2);

        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.clearRect(0, 0, w, h);

        double y = startY;
        int v;

        // Draw the background and cards from left to right, and top to bottom.
        for (int i = 0; i < GameEngine.SIZE; i++) {
            double x = startX;
            for (int j = 0; j < GameEngine.SIZE; j++) {
                gc.drawImage(images[0], x, y, blockSize, blockSize);  // Draw the background

                v = gameEngine.getValue(i, j);

                if (v > 0)  // if a card is in the place, draw it
                    gc.drawImage(images[v], x + padding, y + padding, cardSize, cardSize);

                x += blockSize;
            }
            y += blockSize;
        }

        // The score and "whose turn" are both synced from the server
        scoreLabel.setText("Score: " + gameEngine.getScore());
        levelLabel.setText("Level: " + gameEngine.getLevel());
        comboLabel.setText("Combo: " + gameEngine.getCombo());
        moveCountLabel.setText("# of Moves: " + gameEngine.getMoveCount());
        turnLabel.setText(gameEngine.getTurnText());
        statusLabel.setText(gameEngine.getStatus());

        // Update the chat area only when something new arrived
        String log = gameEngine.getChatLog();
        if (!log.equals(lastChatLog)) {
            lastChatLog = log;
            chatArea.setText(log);
            chatArea.setScrollTop(Double.MAX_VALUE);
        }
    }

    void onWidthChangedWindow(double w) {
        double width = w - boardPane.getBoundsInParent().getMinX();
        boardPane.setMinWidth(width);
        canvas.setWidth(width);
        render();
    }

    void onHeightChangedWindow(double h) {
        double height = h - boardPane.getBoundsInParent().getMinY() - menuBar.getHeight();
        boardPane.setMinHeight(height);
        canvas.setHeight(height);
        render();
    }

    void quit() {
        System.out.println("Bye bye");
        stage.close();
        System.exit(0);
    }

    public void setName(String name) {
        nameLabel.setText(name);
        gameEngine.setPlayerName(name);
    }
}
