import java.util.ArrayList;

/**
 * One game: one board + up to 4 players + whose turn it is.
 * Version 3 allows several Games to run on the server at the same time.
 */
public class Game {
    public static final int MAX_PLAYERS = 4;
    public static final int MOVES_PER_TURN = 4;

    int id;
    ServerEngine engine = new ServerEngine();
    ArrayList<Player> players = new ArrayList<Player>();

    int turn = 0;                       // index of the current player (starts at 0)
    int movesLeft = MOVES_PER_TURN;     // moves this player has left in this turn
    boolean started = false;

    Player lastMovePlayer = null;
    int[] prevBoard = null;
    int prevLevel = 1;
    int prevScore = 0;
    int prevCombo = 0;
    int prevNumOfMoves = 0;
    int prevMovesLeft = MOVES_PER_TURN;

    public Game(int id) {
        this.id = id;
    }

    public boolean isFull() {
        return players.size() >= MAX_PLAYERS;
    }

    public Player currentPlayer() {
        if (players.isEmpty()) return null;
        return players.get(turn);
    }

    public void addPlayer(Player player) {
        player.game = this;
        player.index = players.size();
        players.add(player);
    }

    public void clearUndoSnapshot() {
        lastMovePlayer = null;
        prevBoard = null;
    }

    /** Move to the next player and refill his 4 moves */
    public void nextTurn() {
        if (players.isEmpty()) return;
        turn = (turn + 1) % players.size();
        movesLeft = MOVES_PER_TURN;
        clearUndoSnapshot();
    }
}
