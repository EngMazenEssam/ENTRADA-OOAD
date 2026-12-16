package entrada.service;

import entrada.database.DatabaseConnection;
import entrada.database.DatabaseInitializer;
import entrada.enums.AccountStatus;
import entrada.enums.Role;
import entrada.model.user.Attendee;
import entrada.model.user.EventOrganizer;
import entrada.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.SQLException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RegistrationTest {
    private final String email = "test@example.org";
    private final String password = UUID.randomUUID().toString();
    private String url;
    private UserRepository users;
    private AuthService auth;

    @BeforeEach
    void setup(@TempDir Path directory) {
        url = "jdbc:sqlite:" + directory.resolve("registration.db");
        DatabaseInitializer.initialize(url);
        users = new UserRepository(url);
        auth = new AuthService(users);
    }

    private void registerAttendee() throws SQLException {
        auth.register("Student", email, password, password, Role.ATTENDEE, "");
    }

    @Test
    void attendeeCanLoginAndOnlyHashIsStored() throws SQLException {
        registerAttendee();
        var user = assertInstanceOf(Attendee.class, auth.login(email, password));
        assertEquals(AccountStatus.ACTIVE, user.getAccountStatus());
        try (var connection = DatabaseConnection.getConnection(url);
             var statement = connection.createStatement();
             var rows = statement.executeQuery(
                     "SELECT password_hash FROM users JOIN attendees ON users.id = attendees.user_id")) {
            assertTrue(rows.next());
            String hash = rows.getString("password_hash");
            assertNotEquals(password, hash);
            assertTrue(hash.startsWith("$2"));
        }
    }

    @Test
    void organizerCanLoginWithOrganization() throws SQLException {
        auth.register("Organizer", email, password, password, Role.EVENT_ORGANIZER, "Cairo Events");
        var user = assertInstanceOf(EventOrganizer.class, auth.login(email, password));
        assertEquals("Cairo Events", user.getOrganizationName());
    }

    @Test
    void rejectsDuplicateEmail() throws SQLException {
        registerAttendee();
        assertThrows(IllegalArgumentException.class, () ->
                auth.register("Another", " " + email + " ", password, password, Role.EVENT_ORGANIZER, "Events"));
        assertEquals("Student", auth.login(email, password).getFullName());
    }

    @Test
    void rejectsMissingFields() {
        reject(" ", email, password, password, Role.ATTENDEE);
        reject("Student", "", password, password, Role.ATTENDEE);
        reject("Student", email, "", "", Role.ATTENDEE);
        reject("Student", email, password, "", Role.ATTENDEE);
        reject("Student", email, password, password, Role.EVENT_ORGANIZER);
        reject("Student", email, password, password, null);
    }

    @Test
    void rejectsInvalidEmail() {
        reject("Student", "student@", password, password, Role.ATTENDEE);
    }

    @Test
    void rejectsMismatchedPasswords() {
        reject("Student", email, password, password + " ", Role.ATTENDEE);
    }

    @Test
    void rejectsPasswordsOverBcryptByteLimit() {
        String longPassword = "é".repeat(37);
        reject("Student", email, longPassword, longPassword, Role.ATTENDEE);
    }

    @Test
    void cannotRegisterAdministrator() throws SQLException {
        reject("Student", email, password, password, Role.SYSTEM_ADMINISTRATOR);
        assertNull(users.findByEmail(email));
    }

    private void reject(String name, String address, String input, String confirmation, Role role) {
        assertThrows(IllegalArgumentException.class, () ->
                auth.register(name, address, input, confirmation, role, ""));
    }

    @Test
    void failedRoleInsertRollsBackAccount() throws SQLException {
        try (var connection = DatabaseConnection.getConnection(url);
             var statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TRIGGER fail_insert BEFORE INSERT ON attendees
                    BEGIN SELECT RAISE(ABORT, 'Test failure'); END
                    """);
        }
        assertThrows(SQLException.class, this::registerAttendee);
        assertNull(users.findByEmail(email));
    }
}
