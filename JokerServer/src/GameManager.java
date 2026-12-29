import java.util.ArrayList;

/**
 * Manages all the games on the server.
 * When a new player arrives, put him in a game that has not started yet
 * and is not full. If there is no such game, create a new one for him --
 * that is how several games run at the same time.
 */
public class GameManager {
    static ArrayList<Game> games = new ArrayList<Game>();
    static int nextId = 1;

    /** Is there a game that has not started yet and still has a free seat? */
    public static boolean hasJoinableGame() {
        for (int i = 0; i < games.size(); i++) {
            Game game = games.get(i);
            if (!game.started && !game.isFull())
                return true;
        }
        return false;
    }

    public static Game join(Player player) {
        for (int i = 0; i < games.size(); i++) {
            Game game = games.get(i);
            if (!game.started && !game.isFull()) {
                game.addPlayer(player);
                return game;
            }
        }

        Game game = new Game(nextId);
        nextId++;
        games.add(game);
        game.addPlayer(player);
        return game;
    }

    public static void remove(Game game) {
        games.remove(game);
    }

    public static ArrayList<Game> getGames() {
        return games;
    }
}
