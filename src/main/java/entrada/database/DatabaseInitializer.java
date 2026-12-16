package entrada.database;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/** Creates the application's schema without deleting existing data. */
public final class DatabaseInitializer {
    private static final String SCHEMA_RESOURCE = "/database/schema.sql";

    private DatabaseInitializer() {
    }

    public static void initialize() {
        initialize(DatabaseConnection.getDatabaseUrl());
    }

    public static void initialize(String databaseUrl) {
        String schema = readSchema();
        try (Connection connection = DatabaseConnection.openTransaction(databaseUrl);
             Statement statement = connection.createStatement()) {
            for (String sql : schema.split(";")) {
                String command = sql.trim();
                if (!command.isEmpty()) {
                    statement.execute(command);
                }
            }
            connection.commit();
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not initialize the database", exception);
        }
    }

    private static String readSchema() {
        try (InputStream stream = DatabaseInitializer.class.getResourceAsStream(SCHEMA_RESOURCE)) {
            if (stream == null) {
                throw new IllegalStateException("Database schema resource was not found");
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not read database schema", exception);
        }
    }
}
