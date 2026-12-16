package entrada.database;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseInitializerTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void initializationCreatesSchemaEnforcesForeignKeysAndPreservesData() throws Exception {
        String databaseUrl = "jdbc:sqlite:" + temporaryDirectory.resolve("entrada-test.db").toAbsolutePath();

        DatabaseInitializer.initialize(databaseUrl);

        try (Connection connection = DatabaseConnection.getConnection(databaseUrl)) {
            assertEquals(1, foreignKeysAreEnabled(connection));
            assertEquals(13, tableCount(connection));
            assertThrows(SQLException.class, () -> insertAttendeeWithoutUser(connection));
            insertUser(connection, UUID.randomUUID().toString());
        }

        DatabaseInitializer.initialize(databaseUrl);

        try (Connection connection = DatabaseConnection.getConnection(databaseUrl);
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT COUNT(*) FROM users")) {
            assertTrue(result.next());
            assertEquals(1, result.getInt(1));
        }
    }

    private int foreignKeysAreEnabled(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("PRAGMA foreign_keys")) {
            result.next();
            return result.getInt(1);
        }
    }

    private int tableCount(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%'")) {
            result.next();
            return result.getInt(1);
        }
    }

    private void insertAttendeeWithoutUser(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("INSERT INTO attendees (user_id) VALUES (?)")) {
            statement.setString(1, UUID.randomUUID().toString());
            statement.executeUpdate();
        }
    }

    private void insertUser(Connection connection, String id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO users (id, full_name, email, password_hash, role, account_status, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """)) {
            statement.setString(1, id);
            statement.setString(2, "Test User");
            statement.setString(3, "test@example.com");
            statement.setString(4, "password-hash");
            statement.setString(5, "ATTENDEE");
            statement.setString(6, "ACTIVE");
            statement.setString(7, "2026-12-16T12:00:00");
            statement.executeUpdate();
        }
    }
}
