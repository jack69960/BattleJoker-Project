import java.util.Random;

/**
 * The server-side game engine.
 * Every game (Game) has its own ServerEngine, so several games can run
 * at the same time. Moving, merging and scoring all happen here;
 * the client only displays the result.
 */
public class ServerEngine {
    public static final int LIMIT = 14;
    public static final int SIZE = 4;

    Random random = new Random();
    int[] board = new int[SIZE * SIZE];
    int level = 1;

    // Temporary variables used during one move
    private int combo;
    private int numOfTilesMoved;

    public ServerEngine() {
        reset();
    }

    /** Start a new game: clear the board and place two cards */
    public void reset() {
        board = new int[SIZE * SIZE];
        level = 1;
        random = new Random();
        nextRound();
        nextRound();
    }

    /**
     * Put a new card in a random empty cell
     * @return true if a card was added, false if the board is full
     */
    private boolean nextRound() {
        if (isFull()) return false;
        int i;
        do {
            i = random.nextInt(SIZE * SIZE);
        } while (board[i] > 0);
        board[i] = random.nextInt(level) / 4 + 1;
        return true;
    }

    private boolean isFull() {
        for (int v : board)
            if (v == 0) return false;
        return true;
    }

    /**
     * Check whether any move is still possible: an empty cell exists,
     * or two neighbouring cards are equal.
     */
    public boolean canMove() {
        for (int i = 0; i < board.length; i++)
            if (board[i] == 0) return true;

        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                int v = board[r * SIZE + c];
                if (c + 1 < SIZE && board[r * SIZE + c + 1] == v) return true;
                if (r + 1 < SIZE && board[(r + 1) * SIZE + c] == v) return true;
            }
        }
        return false;
    }

    public boolean isGameOver() {
        return level >= LIMIT || !canMove();
    }

    /**
     * Process one move of one player
     * @return true if the move was valid (the board changed),
     *         false if the direction is invalid or nothing moved
     */
    public boolean move(Player player, String dir) {
        synchronized (this) {
            if (!isDirection(dir)) return false;

            combo = 0;
            numOfTilesMoved = 0;

            if (dir.equals("UP")) {
                for (int i = 0; i < SIZE; i++)
                    moveMerge(player, -SIZE, i, SIZE * (SIZE - 1) + i);
            } else if (dir.equals("DOWN")) {
                for (int i = 0; i < SIZE; i++)
                    moveMerge(player, SIZE, SIZE * (SIZE - 1) + i, i);
            } else if (dir.equals("LEFT")) {
                for (int i = 0; i <= SIZE * (SIZE - 1); i += SIZE)
                    moveMerge(player, -1, i, SIZE - 1 + i);
            } else if (dir.equals("RIGHT")) {
                for (int i = 0; i <= SIZE * (SIZE - 1); i += SIZE)
                    moveMerge(player, 1, SIZE - 1 + i, i);
            }

            // No card moved, so this key press does not count as a move
            if (numOfTilesMoved == 0) return false;

            // More merges give more bonus points (same as the single player version)
            player.score += combo / 5 * 2;
            player.combo = combo;
            player.numOfMoves++;

            if (level < LIMIT)
                nextRound();

            return true;
        }
    }

    private boolean isDirection(String dir) {
        return dir.equals("UP") || dir.equals("DOWN") || dir.equals("LEFT") || dir.equals("RIGHT");
    }

    /**
     * Move and merge one row or one column
     * @param d step size of the movement
     * @param s index of the first element of this row/column
     * @param l index of the last element of this row/column
     */
    private void moveMerge(Player player, int d, int s, int l) {
        int v, j;
        for (int i = s - d; i != l - d; i -= d) {
            j = i;
            if (board[j] <= 0) continue;
            v = board[j];
            board[j] = 0;
            while (j + d != s && board[j + d] == 0)
                j += d;

            if (board[j + d] == 0) {
                j += d;
                board[j] = v;
            } else {
                while (j != s && board[j + d] == v) {
                    j += d;
                    board[j] = 0;
                    v++;
                    player.score++;
                    combo++;
                }
                board[j] = v;
                if (v > level) level = v;
            }
            if (i != j)
                numOfTilesMoved++;
        }
    }
}
