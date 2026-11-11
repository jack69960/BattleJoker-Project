import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;

/**
 * Battle Joker server (Version 3)
 *
 * Message format:
 *   client -> server: type(int) + length(int) + content(byte[])
 *   server -> client: type(int) + data for that type (see Player.java)
 *
 * All game state (board, scores, whose turn) is kept on the server.
 * The client is only a viewer.
 */
public class JokerServer {
    // Message types
    public static final int NAME = 0;
    public static final int COMMAND = 1;
    public static final int MESSAGE = 2;
    public static final int SETTING = 3;
    public static final int PUZZLE = 4;
    public static final int GAMEOVER = 5;
    public static final int TURN = 6;       // whose turn it is now
    public static final int ASSIGN = 7;     // which player number you are
    public static final int SCORES = 8;     // scores of the last game
    public static final int TOP10 = 9;      // historical top 10
    public static final int HOST = 10;      // you are the first player and may start
    public static final int START = 11;     // client asks to start the game
    public static final int CHAT = 12;      // chat message between players

    public static final int PORT = 15556;

    public static Object lockObject = new Object();
    static HashMap<Socket, Player> client = new HashMap<Socket, Player>();

    public JokerServer() throws IOException {
        try {
            Database.connect();
        } catch (Exception ex) {
            System.out.println("Cannot open database!");
            ex.printStackTrace();
        }
        ServerSocket srvServer = new ServerSocket(PORT);
        System.out.println("Battle Joker server started on port " + PORT);

        while (true) {
            Socket socket = srvServer.accept();
            System.out.println("New connection from " + socket.getInetAddress());
            Thread t = new Thread(() -> serve(socket));
            t.start();
        }
    }

    /** One thread per client, reads the messages sent by that client */
    private void serve(Socket socket) {
        Player player = null;
        try {
            DataInputStream in = new DataInputStream(socket.getInputStream());
            DataOutputStream out = new DataOutputStream(socket.getOutputStream());
            player = new Player(socket, out);

            synchronized (lockObject) {
                client.put(socket, player);
            }

            while (true) {
                int dataType = in.readInt();
                int len = in.readInt();
                byte[] buffer = new byte[len];
                in.readFully(buffer, 0, len);
                String data = new String(buffer, StandardCharsets.UTF_8);

                switch (dataType) {
                    case NAME:
                        handleName(player, data);
                        break;
                    case COMMAND:
                        handleCommand(player, data);
                        break;
                    case START:
                        handleStart(player);
                        break;
                    case TOP10:
                        handleTop10(player);
                        break;
                    case MESSAGE:
                        handleChat(player, data);
                        break;
                    case CHAT:
                        handleChat(player, data);
                        break;
                    default:
                        break;
                }
            }
        } catch (IOException ex) {
            System.out.println("Disconnected: " + socket.getInetAddress());
        } finally {
            synchronized (lockObject) {
                client.remove(socket);
                removePlayer(player);
            }
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
    }

    /** The player connects for the first time; the server puts him into a game */
    private void handleName(Player player, String name) {
        synchronized (lockObject) {
            if (player.game != null) return;      // already in a game

            player.name = name;
            Game game = GameManager.join(player);

            player.sendAssign(player.index, game.id);
            broadcastString(game, MESSAGE,
                    name + " joined game " + game.id + " (" + game.players.size() + "/" + Game.MAX_PLAYERS + ")");
            sendPuzzle(game);
            sendTurn(game);

            // The first player may start the game himself
            if (game.players.size() == 1)
                player.sendEmpty(HOST);

            // Start automatically when 4 players have joined
            if (game.players.size() == Game.MAX_PLAYERS)
                startGame(game);
        }
    }

    /** The player pressed an arrow key */
    private void handleCommand(Player player, String command) {
        synchronized (lockObject) {
            Game game = player.game;
            if (game == null || !game.started) {
                player.sendString(MESSAGE, "The game has not started yet.");
                return;
            }
            if (game.currentPlayer() != player) {
                player.sendString(MESSAGE, "It is not your turn.");
                return;
            }
            if (game.movesLeft <= 0) {
                player.sendString(MESSAGE, "No moves left in this turn.");
                return;
            }

            boolean moved = game.engine.move(player, command);
            if (!moved) {
                player.sendString(MESSAGE, "This move does not change the board.");
                return;
            }

            game.movesLeft--;
            sendPuzzle(game);                  // every player sees the new board

            if (game.engine.isGameOver()) {
                finishGame(game);
            } else {
                if (game.movesLeft == 0)
                    game.nextTurn();
                sendTurn(game);                // tell every player whose turn it is
            }
        }
    }

    /** The first player clicked "Start Game" */
    private void handleStart(Player player) {
        synchronized (lockObject) {
            Game game = player.game;
            if (game == null) return;
            if (game.started) {
                player.sendString(MESSAGE, "The game has already started.");
                return;
            }
            if (game.players.get(0) != player) {
                player.sendString(MESSAGE, "Only the first player can start the game.");
                return;
            }
            startGame(game);
        }
    }

    private void startGame(Game game) {
        if (game.started) return;

        game.started = true;
        game.engine.reset();
        game.turn = 0;
        game.movesLeft = Game.MOVES_PER_TURN;
        for (int i = 0; i < game.players.size(); i++) {
            Player p = game.players.get(i);
            p.score = 0;
            p.combo = 0;
            p.numOfMoves = 0;
            p.undoUsed = false;
        }

        broadcastString(game, MESSAGE,
                "Game " + game.id + " started with " + game.players.size() + " player(s)!");
        sendPuzzle(game);
        sendTurn(game);
    }

    /** Game over: record the winner, send the scores, start new games */
    private void finishGame(Game game) {
        // 1. Find the player with the highest score in this game
        Player winner = game.players.get(0);
        for (int i = 1; i < game.players.size(); i++) {
            Player p = game.players.get(i);
            if (p.score > winner.score) winner = p;
        }

        // 2. Store the winner's result in the database
        try {
            Database.putScore(winner.name, winner.score, game.engine.level);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        System.out.println("Game " + game.id + " over. Winner: " + winner.name
                + " score " + winner.score + " level " + game.engine.level);

        // 3. Send the scores of this game to every player
        for (int i = 0; i < game.players.size(); i++)
            game.players.get(i).sendScores(game.players, game.engine.level);

        // 4. Tell the players that the game is over
        for (int i = 0; i < game.players.size(); i++)
            game.players.get(i).sendEmpty(GAMEOVER);

        // 5. Remove this game and put its players into new games
        ArrayList<Player> oldPlayers = new ArrayList<Player>(game.players);
        GameManager.remove(game);
        game.players.clear();

        for (int i = 0; i < oldPlayers.size(); i++) {
            Player p = oldPlayers.get(i);
            p.game = null;
            p.score = 0;
            p.combo = 0;
            p.numOfMoves = 0;

            Game newGame = GameManager.join(p);
            p.sendAssign(p.index, newGame.id);
            broadcastString(newGame, MESSAGE,
                    p.name + " joined game " + newGame.id + " (" + newGame.players.size() + "/" + Game.MAX_PLAYERS + ")");
            sendPuzzle(newGame);
            sendTurn(newGame);

            if (newGame.players.size() == 1)
                p.sendEmpty(HOST);
            if (newGame.players.size() == Game.MAX_PLAYERS)
                startGame(newGame);
        }
    }

    /** The client wants to see the historical top 10 */
    private void handleTop10(Player player) {
        synchronized (lockObject) {
            try {
                ArrayList<HashMap<String, String>> rows = Database.getScores();
                player.sendTop10(rows);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    /** A player sent a chat message */
    private void handleChat(Player player, String text) {
        synchronized (lockObject) {
            Game game = player.game;
            if (game != null)
                broadcastString(game, CHAT, player.name + ": " + text);
        }
    }

    /** A player disconnected: remove him from the game and pass the turn if needed */
    private void removePlayer(Player player) {
        if (player == null || player.game == null) return;

        Game game = player.game;
        player.game = null;

        int index = game.players.indexOf(player);
        if (index < 0) return;

        boolean wasCurrent = (index == game.turn);
        game.players.remove(index);

        for (int i = 0; i < game.players.size(); i++)
            game.players.get(i).index = i;

        if (game.players.isEmpty()) {
            GameManager.remove(game);
            System.out.println("Game " + game.id + " removed (no players left).");
            return;
        }

        // If the first player left, give the right to start to the new first player
        if (!game.started && index == 0)
            game.players.get(0).sendEmpty(HOST);

        if (wasCurrent) {
            game.turn = index % game.players.size();
            game.movesLeft = Game.MOVES_PER_TURN;
        } else if (index < game.turn) {
            game.turn--;
        }

        broadcastString(game, MESSAGE, (player.name == null ? "A player" : player.name) + " left the game.");
        if (game.started) {
            sendPuzzle(game);
            sendTurn(game);
        }
    }

    // ---------------- Small helpers that send to all players ----------------

    public static void broadcastString(Game game, int type, String text) {
        for (int i = 0; i < game.players.size(); i++)
            game.players.get(i).sendString(type, text);
    }

    public static void sendPuzzle(Game game) {
        for (int i = 0; i < game.players.size(); i++)
            game.players.get(i).sendPuzzle(game.engine.board);
    }

    public static void sendTurn(Game game) {
        for (int i = 0; i < game.players.size(); i++)
            game.players.get(i).sendTurn(game);
    }

    public static void main(String[] args) {
        try {
            new JokerServer();
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }
}
