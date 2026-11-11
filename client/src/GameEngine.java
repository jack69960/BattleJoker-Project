/**
 * The client-side "game engine".
 * Note: it only stores the board and the scores for display now.
 * The real moving, merging and scoring happen in ServerEngine on the server.
 */
public class GameEngine {
    // Message types agreed with the server
    public static final int NAME = 0;
    public static final int COMMAND = 1;
    public static final int MESSAGE = 2;
    public static final int SETTING = 3;
    public static final int PUZZLE = 4;
    public static final int GAMEOVER = 5;
    public static final int TURN = 6;
    public static final int ASSIGN = 7;
    public static final int SCORES = 8;
    public static final int TOP10 = 9;
    public static final int HOST = 10;
    public static final int START = 11;
    public static final int CHAT = 12;

    public static final int LIMIT = 14;
    public static final int SIZE = 4;

    public static final String UP = "UP";
    public static final String DOWN = "DOWN";
    public static final String LEFT = "LEFT";
    public static final String RIGHT = "RIGHT";

    volatile int[] board = new int[SIZE * SIZE];

    private static GameEngine instance;
    public volatile boolean gameOver;

    private volatile String playerName = "";
    private volatile int level = 1;
    private volatile int score = 0;
    private volatile int combo = 0;
    private volatile int totalMoveCount = 0;

    // Everything below is information the server sends us
    // (the receiver thread writes it, the JavaFX thread reads it, hence volatile)
    private volatile int myIndex = 0;        // my player number
    private volatile int currentTurn = 0;    // player number of the current turn
    private volatile int movesLeft = 0;      // moves left for the current player
    private volatile int playerCount = 1;    // number of players in this game
    private volatile int gameId = 0;         // game number
    private volatile String currentName = "";
    private volatile String status = "Connecting...";
    private volatile boolean host = false;
    private volatile boolean started = false;

    // Chat history of this game (the receiver thread writes, the JavaFX thread reads)
    private final StringBuffer chatLog = new StringBuffer();

    private GameEngine() {
    }

    public static GameEngine getInstance() {
        if (instance == null)
            instance = new GameEngine();
        return instance;
    }

    public void setBoard(int[] board) {
        this.board = board;
    }

    public int getValue(int r, int c) {
        return board[r * SIZE + c];
    }

    public boolean isGameOver() {
        return gameOver;
    }

    public void setGameOver(boolean gameOver) {
        this.gameOver = gameOver;
    }

    public void setPlayerName(String name) {
        playerName = name;
    }

    public String getPlayerName() {
        return playerName;
    }

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public int getCombo() {
        return combo;
    }

    public void setCombo(int combo) {
        this.combo = combo;
    }

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public int getMoveCount() {
        return totalMoveCount;
    }

    public void setMoveCount(int moveCount) {
        this.totalMoveCount = moveCount;
    }

    public int getMyIndex() {
        return myIndex;
    }

    public void setMyIndex(int myIndex) {
        this.myIndex = myIndex;
    }

    public int getCurrentTurn() {
        return currentTurn;
    }

    public int getMovesLeft() {
        return movesLeft;
    }

    public int getPlayerCount() {
        return playerCount;
    }

    public int getGameId() {
        return gameId;
    }

    public String getCurrentName() {
        return currentName;
    }

    public boolean isHost() {
        return host;
    }

    public void setHost(boolean host) {
        this.host = host;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    /** Called when the server sends a TURN message */
    public void setTurn(int currentTurn, int movesLeft, String currentName,
                        int playerCount, int gameId, boolean started) {
        this.currentTurn = currentTurn;
        this.movesLeft = movesLeft;
        this.currentName = currentName;
        this.playerCount = playerCount;
        this.gameId = gameId;
        this.started = started;
    }

    /** Add one chat line received from the server */
    public void addChat(String line) {
        synchronized (chatLog) {
            chatLog.append(line).append("\n");
        }
    }

    /** The whole chat history, used by the chat area */
    public String getChatLog() {
        synchronized (chatLog) {
            return chatLog.toString();
        }
    }

    /** The line shown in the bottom left corner of the window */
    public String getTurnText() {
        if (!started)
            return "Waiting for players (" + playerCount + "/4)";
        if (currentTurn == myIndex)
            return "YOUR TURN - " + movesLeft + " moves left";
        return currentName + "'s turn";
    }
}
