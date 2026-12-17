package entrada.controller.auth;

import at.favre.lib.crypto.bcrypt.BCrypt;
import entrada.enums.AccountStatus;
import entrada.enums.Role;
import entrada.model.user.*;
import entrada.navigation.Page;
import entrada.repository.UserRepository;
import entrada.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class LoginTest {
    private final UUID id = UUID.randomUUID();
    private final String email = "student@example.org";
    private final String password = UUID.randomUUID().toString();
    private final LocalDateTime created = LocalDateTime.of(2026, 1, 1, 12, 0);
    private Path file;
    private AuthService service;

    @BeforeEach
    void setup(@TempDir Path directory) {
        file = directory.resolve("users.json");
        service = new AuthService(new UserRepository(file));
    }

    private void insertUser(Role role, AccountStatus status) throws Exception {
        String hash = BCrypt.withDefaults().hashToString(4, password.toCharArray());
        Files.writeString(file, """
                [{"id":"%s","fullName":"Test User","email":"%s","passwordHash":"%s",
                  "role":"%s","accountStatus":"%s","createdAt":"%s","organizationName":"Test Events"}]
                """.formatted(id, email, hash, role, status, created));
    }

    @Test
    void attendeeKeepsIdentity() throws Exception {
        insertUser(Role.ATTENDEE, AccountStatus.ACTIVE);
        User user = service.login(" " + email + " ", password);
        assertInstanceOf(Attendee.class, user);
        assertEquals(id, user.getId());
        assertEquals(created, user.getCreatedAt());
        assertEquals(Page.PROFILE, LoginController.dashboardFor(user.getRole()));
    }

    @Test
    void organizerKeepsOrganization() throws Exception {
        insertUser(Role.EVENT_ORGANIZER, AccountStatus.ACTIVE);
        EventOrganizer user = assertInstanceOf(EventOrganizer.class, service.login(email, password));
        assertEquals("Test Events", user.getOrganizationName());
        assertEquals(Page.ORGANIZER_DASHBOARD, LoginController.dashboardFor(user.getRole()));
    }

    @Test
    void administratorGetsAdminDashboard() throws Exception {
        insertUser(Role.SYSTEM_ADMINISTRATOR, AccountStatus.ACTIVE);
        User user = service.login(email, password);
        assertInstanceOf(SystemAdministrator.class, user);
        assertEquals(Page.ADMIN_DASHBOARD, LoginController.dashboardFor(user.getRole()));
    }

    @Test
    void wrongPasswordAndUnknownEmailGiveSameMessage() throws Exception {
        insertUser(Role.ATTENDEE, AccountStatus.ACTIVE);
        assertEquals("Incorrect email or password.", rejection(email, password + " "));
        assertEquals("Incorrect email or password.", rejection("unknown@example.org", password));
    }

    @Test
    void requiresBothFields() {
        assertEquals("Enter your email and password.", rejection(" ", password));
        assertEquals("Enter your email and password.", rejection(email, ""));
    }

    @Test
    void rejectsMalformedEmail() {
        assertEquals("Enter a valid email address.", rejection("student@", password));
    }

    @ParameterizedTest
    @EnumSource(value = AccountStatus.class, names = {"SUSPENDED", "DEACTIVATED"})
    void rejectsInactiveAccounts(AccountStatus status) throws Exception {
        insertUser(Role.ATTENDEE, status);
        assertEquals("This account is not active.", rejection(email, password));
    }

    private String rejection(String address, String input) {
        return assertThrows(IllegalArgumentException.class, () -> service.login(address, input)).getMessage();
    }
}
