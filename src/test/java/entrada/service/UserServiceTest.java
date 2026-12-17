package entrada.service;

import entrada.enums.Role;
import entrada.model.user.EventOrganizer;
import entrada.model.user.User;
import entrada.navigation.Page;
import entrada.repository.UserRepository;
import entrada.session.UserSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class UserServiceTest {
    private final String email = "ada@example.org";
    private final String password = UUID.randomUUID().toString();
    private final UserSession session = new UserSession();
    private Path file;
    private AuthService auth;
    private UserService service;

    @BeforeEach
    void setup(@TempDir Path directory) throws IOException {
        file = directory.resolve("users.json");
        UserRepository users = new UserRepository(file);
        auth = new AuthService(users);
        auth.register("Ada", email, password, password, Role.ATTENDEE, "");
        session.setCurrentUser(auth.login(email, password));
        service = new UserService(users, session);
    }

    @Test
    void editsPersistAcrossStartupAndNewLogin() throws IOException {
        User original = new UserRepository(file).findByEmail(email);
        service.updateProfile(" Ada Ali ", " ada.ali@example.org ");
        assertEquals("Ada Ali", session.getCurrentUser().getFullName());
        assertEquals("ada.ali@example.org", session.getCurrentUser().getEmail());
        session.logout();
        assertNull(session.getCurrentUser());
        assertFalse(session.isAuthenticated());
        assertThrows(IllegalStateException.class, () -> service.updateProfile("Other", email));
        assertFalse(session.canAccess(Page.PROFILE));

        AuthService restarted = new AuthService(new UserRepository(file));
        User saved = restarted.login("ada.ali@example.org", password);
        assertEquals(original.getId(), saved.getId());
        assertEquals(original.getRole(), saved.getRole());
        assertEquals(original.getAccountStatus(), saved.getAccountStatus());
        assertEquals(original.getCreatedAt(), saved.getCreatedAt());
        assertEquals("Ada Ali", saved.getFullName());
        assertThrows(IllegalArgumentException.class, () -> restarted.login(email, password));
    }

    @Test
    void nameOnlyEditKeepsCurrentEmail() throws IOException {
        service.updateProfile("Ada Ali", email);
        assertEquals("Ada Ali", auth.login(email, password).getFullName());
        assertEquals(email, session.getCurrentUser().getEmail());
    }

    @Test
    void suspendedAccountLeavesSessionUnchanged() throws IOException {
        Files.writeString(file, Files.readString(file).replace("ACTIVE", "SUSPENDED"));
        assertThrows(IllegalStateException.class, () -> service.updateProfile("Other", "other@example.org"));
        assertEquals("Ada", session.getCurrentUser().getFullName());
        assertEquals(email, session.getCurrentUser().getEmail());
    }

    @Test
    void invalidAndDuplicateDetailsLeaveAccountUnchanged() throws IOException {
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
    void passwordChangeRequiresCurrentPasswordAndMatchingConfirmation() throws IOException {
        String next = UUID.randomUUID().toString();
        assertThrows(IllegalArgumentException.class, () -> service.changePassword("wrong", next, next));
        assertThrows(IllegalArgumentException.class, () -> service.changePassword(password, next, "different"));
        assertEquals(email, auth.login(email, password).getEmail());

        service.changePassword(password, next, next);
        assertTrue(session.getCurrentUser().matchesPassword(next));
        String json = Files.readString(file);
        assertFalse(json.contains(password));
        assertFalse(json.contains(next));
        AuthService restarted = new AuthService(new UserRepository(file));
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
