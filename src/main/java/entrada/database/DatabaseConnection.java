package entrada.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/** Creates SQLite connections with foreign-key enforcement enabled. */
public final class DatabaseConnection {
    private static final String DEFAULT_URL = "jdbc:sqlite:entrada.db";

    private DatabaseConnection() {
    }

    public static Connection getConnection() throws SQLException {
        return getConnection(getDatabaseUrl());
    }

    public static Connection getConnection(String databaseUrl) throws SQLException {
        Connection connection = DriverManager.getConnection(databaseUrl);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
        }
        return connection;
    }

    public static Connection openTransaction() throws SQLException {
        Connection connection = getConnection();
        connection.setAutoCommit(false);
        return connection;
    }

    public static Connection openTransaction(String databaseUrl) throws SQLException {
        Connection connection = getConnection(databaseUrl);
        connection.setAutoCommit(false);
        return connection;
    }

    public static String getDatabaseUrl() {
        return System.getProperty("entrada.database.url", DEFAULT_URL);
    }
}
