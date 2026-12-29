import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;

/**
 * Client network part: connect to the server, send key presses,
 * and receive every message the server sends.
 */
public class Client {
    private String ipAdress;
    private int tcpPort;
    private Socket socket;
    private DataInputStream in;
    private DataOutputStream out;

    // Scores sent by the server, used by ScoreboardWindow
    public static ArrayList<String> lastScoreLines = new ArrayList<String>();
    public static ArrayList<String> topScoreLines = new ArrayList<String>();

    public Client(String ipAddress, int tcpPort) {
        this.ipAdress = ipAddress;
        this.tcpPort = tcpPort;
    }

    public void disconnect() {
        try {
            if (socket != null) socket.close();
            socket = null;
            in = null;
            out = null;
        } catch (IOException e) {
            System.out.println("Disconnect");
        }
    }

    public void connect() throws IOException {
        socket = new Socket(ipAdress, tcpPort);
        in = new DataInputStream(socket.getInputStream());
        out = new DataOutputStream(socket.getOutputStream());
    }

    /** Client -> server: type + length + content */
    public void send(int dataType, String data) throws IOException {
        byte[] bytes = data.getBytes(StandardCharsets.UTF_8);
        out.writeInt(dataType);
        out.writeInt(bytes.length);
        out.write(bytes, 0, bytes.length);
        out.flush();
    }

    public void sendName(String name) throws IOException {
        send(GameEngine.NAME, name);
    }

    public void sendCommand(String dir) throws IOException {
        send(GameEngine.COMMAND, dir);
    }

    public void sendStart() throws IOException {
        send(GameEngine.START, "");
    }

    /** Client -> server: "I will wait for the next game" */
    public void sendWait() throws IOException {
        send(GameEngine.WAIT, "");
    }

    public void requestTop10() throws IOException {
        send(GameEngine.TOP10, "");
    }

    public void sendChat(String text) throws IOException {
        send(GameEngine.CHAT, text);
    }

    public void uploadPuzzle(int[] puzzle) throws IOException {
        String data = "";

        for (int i = 0; i < puzzle.length; i++) {
            if (i > 0) {
                data += " ";
            }

            data += puzzle[i];
        }

        send(GameEngine.UPLOAD_PUZZLE, data);
    }

    public void sendUndo() throws IOException {
        send(GameEngine.UNDO, "");
    }

    /** Receive one message from the server and update GameEngine */
    public void receive() throws IOException {
        int dataType = in.readInt();
        GameEngine engine = GameEngine.getInstance();

        switch (dataType) {
            case GameEngine.PUZZLE:
                handleReceivePuzzle();
                break;

            case GameEngine.TURN: {
                int currentTurn = in.readInt();
                int movesLeft = in.readInt();
                String currentName = in.readUTF();
                int playerCount = in.readInt();
                int gameId = in.readInt();
                boolean started = in.readInt() == 1;
                engine.setTurn(currentTurn, movesLeft, currentName, playerCount, gameId, started);
                break;
            }

            case GameEngine.ASSIGN: {
                int myIndex = in.readInt();
                int gameId = in.readInt();
                engine.setMyIndex(myIndex);
                engine.setStatus("You are player " + (myIndex + 1) + " in game " + gameId);
                break;
            }

            case GameEngine.MESSAGE:
                engine.setStatus(in.readUTF());
                break;

            case GameEngine.CHAT:
                engine.addChat(in.readUTF());
                break;

            case GameEngine.HOST:
                engine.setHost(true);
                engine.setStatus("You are the first player. Game > Start Game, or wait for 4 players.");
                break;

            case GameEngine.SCORES:
                handleScores();
                break;

            case GameEngine.TOP10:
                handleTop10();
                break;

            case GameEngine.GAMEOVER:
                engine.setGameOver(true);
                break;

            case GameEngine.JOIN_PROMPT:
                handleJoinPrompt();
                break;

            default:
                break;
        }
        GameWindow.requestRender();
    }

    /** Board: rows, columns, then the 16 cells */
    private void handleReceivePuzzle() throws IOException {
        int rows = in.readInt();
        int cols = in.readInt();

        int[] puzzle = new int[rows * cols];
        for (int i = 0; i < puzzle.length; i++) {
            puzzle[i] = in.readInt();
        }


        int score = in.readInt();
        int level = in.readInt();
        int combo = in.readInt();
        int moves = in.readInt();

        GameEngine engine = GameEngine.getInstance();
        engine.setBoard(puzzle);
        engine.setScore(score);
        engine.setLevel(level);
        engine.setCombo(combo);
        engine.setMoveCount(moves);
    }

    /** Scores of every player in the last game */
    private void handleScores() throws IOException {
        int count = in.readInt();
        ArrayList<String> lines = new ArrayList<String>();
        for (int i = 0; i < count; i++) {
            String name = in.readUTF();
            int score = in.readInt();
            int level = in.readInt();
            lines.add(String.format("%-10s | score %5d | level %d", name, score, level));
        }
        synchronized (lastScoreLines) {
            lastScoreLines.clear();
            lastScoreLines.addAll(lines);
        }
    }

    /** Historical top 10; show it in a window as soon as it arrives */
    private void handleTop10() throws IOException {
        int count = in.readInt();
        final ArrayList<String> lines = new ArrayList<String>();
        for (int i = 0; i < count; i++) {
            String name = in.readUTF();
            String score = in.readUTF();
            String level = in.readUTF();
            String time = in.readUTF();
            if (time.length() > 16) time = time.substring(0, 16);
            lines.add(String.format("%-10s | score %5s | level %-3s | %s", name, score, level, time));
        }
        synchronized (topScoreLines) {
            topScoreLines.clear();
            topScoreLines.addAll(lines);
        }

        Platform.runLater(new Runnable() {
            public void run() {
                try {
                    new ScoreboardWindow("Top 10 Scores", topScoreLines);
                } catch (IOException ex) {
                    ex.printStackTrace();
                }
            }
        });
    }

    /**
     * Every game is full or has already started, so the player is asked
     * whether to wait for the next game or leave (Version 2 rule).
     * "Wait" puts him into a new game, "Leave" closes the connection.
     */
    private void handleJoinPrompt() {
        GameEngine.getInstance().setStatus("All games are full or already started.");

        Platform.runLater(new Runnable() {
            public void run() {
                Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
                alert.setTitle("Battle Joker");
                alert.setHeaderText("All games are full or already started");
                alert.setContentText("Do you want to wait for the next game or leave?");

                ButtonType waitButton = new ButtonType("Wait for next game", ButtonBar.ButtonData.OK_DONE);
                ButtonType leaveButton = new ButtonType("Leave", ButtonBar.ButtonData.CANCEL_CLOSE);
                alert.getButtonTypes().setAll(waitButton, leaveButton);

                ButtonType answer = alert.showAndWait().orElse(leaveButton);

                if (answer == waitButton) {
                    try {
                        sendWait();
                        GameEngine.getInstance().setStatus("Waiting for the next game...");
                    } catch (IOException ex) {
                        System.out.println("disconnected");
                        BattleJoker.endprogram();
                    }
                } else {
                    System.out.println("Player chose to leave");
                    BattleJoker.endprogram();
                }
            }
        });
    }

}
