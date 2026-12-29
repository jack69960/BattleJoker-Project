import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashMap;

/**
 * One player, from the server's point of view.
 * All the methods that send messages to the client live here,
 * so the protocol is handled in one place.
 */
public class Player {
    String name;
    int score = 0;
    int combo = 0;
    int numOfMoves = 0;

    int index = 0;              // seat number in the current game, 0-3
    boolean undoUsed = false;
    boolean jackRefilled = false;
    boolean queenRefilled = false;
    boolean kingRefilled = false;

    Socket socket;
    public DataOutputStream out;
    Game game;                  // current game, null before joining one

    public Player(Socket socket, DataOutputStream out) {
        this.socket = socket;
        this.out = out;
    }

    /** Send a plain text message (shown on the client's status label) */
    public synchronized void sendString(int type, String text) {
        try {
            out.writeInt(type);
            out.writeUTF(text);
            out.flush();
        } catch (IOException ex) {
            System.out.println("Send failed to " + name);
        }
    }

    /** Send a message with no body, for example GAMEOVER or HOST */
    public synchronized void sendEmpty(int type) {
        try {
            out.writeInt(type);
            out.flush();
        } catch (IOException ex) {
            System.out.println("Send failed to " + name);
        }
    }

    /** Tell the client its seat number and the id of its game */
    public synchronized void sendAssign(int index, int gameId) {
        try {
            out.writeInt(JokerServer.ASSIGN);
            out.writeInt(index);
            out.writeInt(gameId);
            out.flush();
        } catch (IOException ex) {
            System.out.println("Send failed to " + name);
        }
    }

    /** Send the board: rows, columns, then the 16 cells */
    public synchronized void sendPuzzle(int[] board) {
        try {
            out.writeInt(JokerServer.PUZZLE);
            out.writeInt(ServerEngine.SIZE);
            out.writeInt(ServerEngine.SIZE);

            for (int i = 0; i < board.length; i++) {
                out.writeInt(board[i]);
            }

            // This player's current statistics
            out.writeInt(score);
            out.writeInt(game.engine.level);
            out.writeInt(combo);
            out.writeInt(numOfMoves);

            out.flush();
        } catch (IOException ex) {
            System.out.println("Send failed to " + name);
        }
    }

    /** Tell this client whose turn it is and how many moves are left */
    public synchronized void sendTurn(Game game) {
        try {
            Player current = game.currentPlayer();
            out.writeInt(JokerServer.TURN);
            out.writeInt(game.turn);                 // index of the current player
            out.writeInt(game.movesLeft);            // moves left for this player
            out.writeUTF(current == null ? "" : current.name);
            out.writeInt(game.players.size());       // number of players
            out.writeInt(game.id);
            out.writeInt(game.started ? 1 : 0);
            out.flush();
        } catch (IOException ex) {
            System.out.println("Send failed to " + name);
        }
    }

    /** Send the scores of every player in the game that just finished */
    public synchronized void sendScores(ArrayList<Player> players, int level) {
        try {
            out.writeInt(JokerServer.SCORES);
            out.writeInt(players.size());
            for (int i = 0; i < players.size(); i++) {
                Player p = players.get(i);
                out.writeUTF(p.name == null ? "?" : p.name);
                out.writeInt(p.score);
                out.writeInt(level);
            }
            out.flush();
        } catch (IOException ex) {
            System.out.println("Send failed to " + name);
        }
    }

    /** Send the historical top 10 (read from the server database) */
    public synchronized void sendTop10(ArrayList<HashMap<String, String>> rows) {
        try {
            out.writeInt(JokerServer.TOP10);
            out.writeInt(rows.size());
            for (int i = 0; i < rows.size(); i++) {
                HashMap<String, String> m = rows.get(i);
                out.writeUTF(m.get("name") == null ? "?" : m.get("name"));
                out.writeUTF(m.get("score") == null ? "0" : m.get("score"));
                out.writeUTF(m.get("level") == null ? "0" : m.get("level"));
                out.writeUTF(m.get("time") == null ? "" : m.get("time"));
            }
            out.flush();
        } catch (IOException ex) {
            System.out.println("Send failed to " + name);
        }
    }
}
