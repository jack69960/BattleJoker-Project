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
    public static final int JOIN_PROMPT = 13;   // all games full/started: wait or leave?
    public static final int WAIT = 14;          // tell the server we wait for the next game
    public static final int UPLOAD_PUZZLE = 15;
    public static final int UNDO = 16;

    public static final int LIMIT = 14;
    public static final int SIZE = 4;

    public static final String UP = "UP";
    public static final String DOWN = "DOWN";
    public static final String LEFT = "LEFT";
    public static final String RIGHT = "RIGHT";

    private int[] board = new int[SIZE * SIZE];

    private static GameEngine instance;
    private boolean gameOver;

    private String playerName = "";
    private int level = 1;
    private int score = 0;
    private int combo = 0;
    private int totalMoveCount = 0;

    // Everything below is information the server sends us
    // (all reads and writes use synchronized methods)
    private int myIndex = 0;        // my player number
    private int currentTurn = 0;    // player number of the current turn
    private int movesLeft = 0;      // moves left for the current player
    private int playerCount = 1;    // number of players in this game
    private int gameId = 0;         // game number
    private String currentName = "";
    private String status = "Connecting...";
    private boolean host = false;
    private boolean started = false;

    // Chat history of this game (the receiver thread writes, the JavaFX thread reads)
    private final StringBuffer chatLog = new StringBuffer();

    private GameEngine() {
    }

    public static synchronized GameEngine getInstance() {
        if (instance == null)
            instance = new GameEngine();
        return instance;
    }

    public synchronized void setBoard(int[] board) {
        this.board = board;
    }

    public synchronized int[] getBoardSnapshot() {
        return board.clone();
    }

    public synchronized int getValue(int r, int c) {
        return board[r * SIZE + c];
    }

    public synchronized boolean isGameOver() {
        return gameOver;
    }

    public synchronized void setGameOver(boolean gameOver) {
        this.gameOver = gameOver;
    }

    public synchronized void setPlayerName(String name) {
        playerName = name;
    }

    public synchronized String getPlayerName() {
        return playerName;
    }

    public synchronized int getScore() {
        return score;
    }

    public synchronized void setScore(int score) {
        this.score = score;
    }

    public synchronized int getCombo() {
        return combo;
    }

    public synchronized void setCombo(int combo) {
        this.combo = combo;
    }

    public synchronized int getLevel() {
        return level;
    }

    public synchronized void setLevel(int level) {
        this.level = level;
    }

    public synchronized int getMoveCount() {
        return totalMoveCount;
    }

    public synchronized void setMoveCount(int moveCount) {
        this.totalMoveCount = moveCount;
    }

    public synchronized int getMyIndex() {
        return myIndex;
    }

    public synchronized void setMyIndex(int myIndex) {
        this.myIndex = myIndex;
    }

    public synchronized int getCurrentTurn() {
        return currentTurn;
    }

    public synchronized int getMovesLeft() {
        return movesLeft;
    }

    public synchronized int getPlayerCount() {
        return playerCount;
    }

    public synchronized int getGameId() {
        return gameId;
    }

    public synchronized String getCurrentName() {
        return currentName;
    }

    public synchronized boolean isHost() {
        return host;
    }

    public synchronized void setHost(boolean host) {
        this.host = host;
    }

    public synchronized String getStatus() {
        return status;
    }

    public synchronized void setStatus(String status) {
        this.status = status;
    }

    /** Called when the server sends a TURN message */
    public synchronized void setTurn(int currentTurn, int movesLeft, String currentName,
                                     int playerCount, int gameId, boolean started) {
        this.currentTurn = currentTurn;
        this.movesLeft = movesLeft;
        this.currentName = currentName;
        this.playerCount = playerCount;
        this.gameId = gameId;
        this.started = started;
    }

    /** Add one chat line received from the server */
    public synchronized void addChat(String line) {
        synchronized (chatLog) {
            chatLog.append(line).append("\n");
        }
    }

    /** The whole chat history, used by the chat area */
    public synchronized String getChatLog() {
        synchronized (chatLog) {
            return chatLog.toString();
        }
    }

    /** The line shown in the bottom left corner of the window */
    public synchronized String getTurnText() {
        String roomTag = (gameId > 0) ? "[Game " + gameId + "] " : "";
        if (!started)
            return roomTag + "Waiting for players (" + playerCount + "/4)";
        if (currentTurn == myIndex)
            return roomTag + "YOUR TURN - " + movesLeft + " moves left";
        return roomTag + currentName + "'s turn";
    }
}
