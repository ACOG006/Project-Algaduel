package algoduel.db;

import algoduel.history.GameRecord;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Optional database storage for game results (plain JDBC).
 *
 * Security rules:
 *  - The URL, user and password are NEVER written in the code. They come from the
 *    environment variables ALGODUEL_DB_URL, ALGODUEL_DB_USER and ALGODUEL_DB_PASSWORD.
 *  - Every SQL statement is a PreparedStatement with ? placeholders (no string joining).
 *  - Connections, statements and result sets are closed with try-with-resources.
 *
 * You also need the JDBC driver jar of your database on the classpath.
 */
public final class ResultRepository {

    private final String url;
    private final String user;
    private final String password;

    public ResultRepository(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    /** Reads the settings from the environment. Returns empty if no database is configured. */
    public static Optional<ResultRepository> fromEnvironment() {
        String url = System.getenv("ALGODUEL_DB_URL");
        if (url == null || url.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(new ResultRepository(url,
                System.getenv("ALGODUEL_DB_USER"), System.getenv("ALGODUEL_DB_PASSWORD")));
    }

    private Connection open() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    /** Creates the table on the first run. */
    public void createTableIfMissing() throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS game_result ("
                + "game VARCHAR(20), white_bot VARCHAR(50), black_bot VARCHAR(50), result VARCHAR(20), "
                + "move_count INT, moves VARCHAR(8000))";
        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.executeUpdate();
        }
    }

    /** Stores one finished game. */
    public void save(GameRecord record) throws SQLException {
        String sql = "INSERT INTO game_result (game, white_bot, black_bot, result, move_count, moves) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, record.game());
            statement.setString(2, record.white());
            statement.setString(3, record.black());
            statement.setString(4, record.result().name());
            statement.setInt(5, record.moves().size());
            statement.setString(6, String.join(" ", record.moves()));
            statement.executeUpdate();
        }
    }

    /** Counts the games of one game type won by one bot (as white or as black). */
    public int countWins(String game, String botName) throws SQLException {
        String sql = "SELECT COUNT(*) FROM game_result WHERE game = ? "
                + "AND ((white_bot = ? AND result = 'WHITE_WINS') OR (black_bot = ? AND result = 'BLACK_WINS'))";
        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, game);
            statement.setString(2, botName);
            statement.setString(3, botName);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? rows.getInt(1) : 0;
            }
        }
    }
}
