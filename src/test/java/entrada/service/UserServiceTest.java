package entrada.service;

import entrada.database.DatabaseConnection;
import entrada.database.DatabaseInitializer;
import entrada.enums.Role;
import entrada.model.user.EventOrganizer;
import entrada.model.user.User;
import entrada.navigation.Page;
import entrada.repository.UserRepository;
import entrada.session.UserSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.SQLException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class UserServiceTest {
    private final String email = "ada@example.org";
    private final String password = UUID.randomUUID().toString();
    private final UserSession session = new UserSession();
    private String url;
    private AuthService auth;
    private UserService service;

    @BeforeEach
    void setup(@TempDir Path directory) throws SQLException {
        url = "jdbc:sqlite:" + directory.resolve("profile.db");
        DatabaseInitializer.initialize(url);
        UserRepository users = new UserRepository(url);
        auth = new AuthService(users);
        auth.register("Ada", email, password, password, Role.ATTENDEE, "");
        session.setCurrentUser(auth.login(email, password));
        service = new UserService(users, session);
    }

    @Test
    void editsPersistAcrossStartupAndNewLogin() throws SQLException {
        User original = session.getCurrentUser();
        service.updateProfile(" Ada Ali ", " ada.ali@example.org ");
        assertEquals("Ada Ali", session.getCurrentUser().getFullName());
        assertEquals("ada.ali@example.org", session.getCurrentUser().getEmail());
        session.logout();
        assertNull(session.getCurrentUser());
        assertFalse(session.canAccess(Page.PROFILE));

        DatabaseInitializer.initialize(url);
        AuthService restarted = new AuthService(new UserRepository(url));
        User saved = restarted.login("ada.ali@example.org", password);
        assertEquals(original.getId(), saved.getId());
        assertEquals("Ada Ali", saved.getFullName());
        assertThrows(IllegalArgumentException.class, () -> restarted.login(email, password));
    }

    @Test
    void nameOnlyEditKeepsCurrentEmail() throws SQLException {
        service.updateProfile("Ada Ali", email);
        assertEquals("Ada Ali", auth.login(email, password).getFullName());
        assertEquals(email, session.getCurrentUser().getEmail());
    }

    @Test
    void failedDatabaseWriteLeavesSessionUnchanged() throws SQLException {
        try (var connection = DatabaseConnection.getConnection(url);
             var statement = connection.prepareStatement("UPDATE users SET account_status = 'SUSPENDED' WHERE id = ?")) {
            statement.setString(1, session.getCurrentUser().getId().toString());
            statement.executeUpdate();
        }
        assertThrows(SQLException.class, () -> service.updateProfile("Other", "other@example.org"));
        assertEquals("Ada", session.getCurrentUser().getFullName());
        assertEquals(email, session.getCurrentUser().getEmail());
    }

    @Test
    void invalidAndDuplicateDetailsLeaveAccountUnchanged() throws SQLException {
        auth.register("Other", "other@example.org", password, password, Role.ATTENDEE, "");
        assertThrows(IllegalArgumentException.class, () -> service.updateProfile(" ", email));
        assertThrows(IllegalArgumentException.class, () -> service.updateProfile("Ada", " "));
        assertThrows(IllegalArgumentException.class, () -> service.updateProfile("Ada", "ada@"));
        assertThrows(IllegalArgumentException.class, () -> service.updateProfile("Other", "other@example.org"));
        assertEquals("Ada", session.getCurrentUser().getFullName());
        assertEquals(email, session.getCurrentUser().getEmail());
        assertEquals("Ada", auth.login(email, password).getFullName());
    }

    @Test
    void passwordChangeRequiresCurrentPasswordAndMatchingConfirmation() throws SQLException {
        String next = UUID.randomUUID().toString();
        assertThrows(IllegalArgumentException.class, () -> service.changePassword("wrong", next, next));
        assertThrows(IllegalArgumentException.class, () -> service.changePassword(password, next, "different"));
        assertEquals(email, auth.login(email, password).getEmail());

        service.changePassword(password, next, next);
        assertTrue(session.getCurrentUser().matchesPassword(next));
        DatabaseInitializer.initialize(url);
        AuthService restarted = new AuthService(new UserRepository(url));
        assertThrows(IllegalArgumentException.class, () -> restarted.login(email, password));
        assertEquals(email, restarted.login(email, next).getEmail());
    }

    @Test
    void profileRequiresActiveAttendee() {
        session.getCurrentUser().suspend();
        assertThrows(IllegalStateException.class, () -> service.updateProfile("Test", email));
        session.logout();
        assertThrows(IllegalStateException.class, () -> service.changePassword(password, "test", "test"));
        session.setCurrentUser(new EventOrganizer("Test", email, "hash", "Club"));
        assertThrows(IllegalStateException.class, () -> service.updateProfile("Test", email));
    }
}
