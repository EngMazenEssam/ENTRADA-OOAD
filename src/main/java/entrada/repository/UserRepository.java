package entrada.repository;

import entrada.database.DatabaseConnection;
import entrada.enums.AccountStatus;
import entrada.enums.Role;
import entrada.model.user.*;

import java.sql.*;
import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.util.UUID;

public class UserRepository {
    private final String databaseUrl;

    public UserRepository() {
        this(DatabaseConnection.getDatabaseUrl());
    }

    public UserRepository(String databaseUrl) {
        this.databaseUrl = databaseUrl;
    }

    public User findByEmail(String email) throws SQLException {
        String sql = """
                SELECT u.*, o.organization_name
                FROM users u LEFT JOIN organizers o ON o.user_id = u.id
                WHERE u.email = ?
                """;
        try (Connection connection = DatabaseConnection.getConnection(databaseUrl);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, email);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? readUser(rows) : null;
            }
        } catch (IllegalArgumentException | DateTimeException exception) {
            throw new SQLException("Invalid account record", exception);
        }
    }

    // User keeps its hash private, so the service supplies the same hash for storage.
    public void save(User user, String passwordHash) throws SQLException {
        String roleSql = switch (user.getRole()) {
            case ATTENDEE -> "INSERT INTO attendees (user_id) VALUES (?)";
            case EVENT_ORGANIZER -> "INSERT INTO organizers (user_id, organization_name) VALUES (?, ?)";
            case SYSTEM_ADMINISTRATOR -> throw new IllegalArgumentException("Cannot register administrators.");
        };
        String sql = """
                INSERT INTO users (id, full_name, email, password_hash, role, account_status, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = DatabaseConnection.openTransaction(databaseUrl)) {
            try (PreparedStatement account = connection.prepareStatement(sql);
                 PreparedStatement details = connection.prepareStatement(roleSql)) {
                String id = user.getId().toString();
                account.setString(1, id);
                account.setString(2, user.getFullName());
                account.setString(3, user.getEmail());
                account.setString(4, passwordHash);
                account.setString(5, user.getRole().name());
                account.setString(6, user.getAccountStatus().name());
                account.setString(7, user.getCreatedAt().toString());
                account.executeUpdate();

                details.setString(1, id);
                if (user instanceof EventOrganizer organizer) {
                    details.setString(2, organizer.getOrganizationName());
                }
                details.executeUpdate();
                connection.commit();
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    public void updateProfile(UUID id, String name, String email) throws SQLException {
        String sql = """
                UPDATE users SET full_name = ?, email = ?
                WHERE id = ? AND role = 'ATTENDEE' AND account_status = 'ACTIVE'
                """;
        try (Connection connection = DatabaseConnection.getConnection(databaseUrl);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            statement.setString(2, email);
            statement.setString(3, id.toString());
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Profile unavailable");
            }
        }
    }

    public void updatePassword(UUID id, String hash) throws SQLException {
        String sql = """
                UPDATE users SET password_hash = ?
                WHERE id = ? AND role = 'ATTENDEE' AND account_status = 'ACTIVE'
                """;
        try (Connection connection = DatabaseConnection.getConnection(databaseUrl);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, hash);
            statement.setString(2, id.toString());
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Profile unavailable");
            }
        }
    }

    private User readUser(ResultSet row) throws SQLException {
        UUID id = UUID.fromString(row.getString("id"));
        String name = row.getString("full_name");
        String email = row.getString("email");
        String hash = row.getString("password_hash");
        AccountStatus status = AccountStatus.valueOf(row.getString("account_status"));
        LocalDateTime created = LocalDateTime.parse(row.getString("created_at").replace(' ', 'T'));

        return switch (Role.valueOf(row.getString("role"))) {
            case ATTENDEE -> new Attendee(id, name, email, hash, status, created);
            case EVENT_ORGANIZER -> new EventOrganizer(id, name, email, hash, status, created,
                    row.getString("organization_name"));
            case SYSTEM_ADMINISTRATOR -> new SystemAdministrator(id, name, email, hash, status, created);
        };
    }
}
