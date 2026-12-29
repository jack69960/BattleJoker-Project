import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;

/**
 * The database now lives on the server side
 * (the client no longer needs SQLite).
 */
public class Database {
    final static String url = "jdbc:sqlite:data/battleJoker.db";
    static Connection conn;

    public static void connect() throws SQLException {
        if (conn == null) {
            new File("data").mkdirs();
            conn = DriverManager.getConnection(url);

            // If the database file is new, create the table first
            Statement statement = conn.createStatement();
            statement.execute("CREATE TABLE IF NOT EXISTS scores (name TEXT, score INTEGER, level INTEGER, time TEXT)");
            statement.close();
        }
    }

    public static void disconnect() throws SQLException {
        if (conn != null) {
            conn.close();
            conn = null;
        }
    }

    public static ArrayList<HashMap<String, String>> getScores() throws SQLException {
        String sql = "SELECT * FROM scores ORDER BY score DESC LIMIT 10";
        ArrayList<HashMap<String, String>> data = new ArrayList<HashMap<String, String>>();
        Statement statement = conn.createStatement();
        ResultSet resultSet = statement.executeQuery(sql);
        while (resultSet.next()) {
            HashMap<String, String> m = new HashMap<String, String>();
            m.put("name", resultSet.getString("name"));
            m.put("score", resultSet.getString("score"));
            m.put("level", resultSet.getString("level"));
            m.put("time", resultSet.getString("time"));
            data.add(m);
        }
        statement.close();
        return data;
    }

    public static void putScore(String name, int score, int level) throws SQLException {
        String sql = "INSERT INTO scores (name, score, level, time) VALUES (?, ?, ?, datetime('now', '+8 hours'))";
        PreparedStatement statement = conn.prepareStatement(sql);
        statement.setString(1, name);
        statement.setInt(2, score);
        statement.setInt(3, level);
        statement.executeUpdate();
        statement.close();
    }
}
