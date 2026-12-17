package entrada.service;

import entrada.enums.AccountStatus;
import entrada.enums.Role;
import entrada.model.user.Attendee;
import entrada.model.user.EventOrganizer;
import entrada.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RegistrationTest {
    private final String email = "test@example.org";
    private final String password = UUID.randomUUID().toString();
    private Path file;
    private UserRepository users;
    private AuthService auth;

    @BeforeEach
    void setup(@TempDir Path directory) {
        file = directory.resolve("users.json");
        users = new UserRepository(file);
        auth = new AuthService(users);
    }

    private void registerAttendee() throws IOException {
        auth.register("Student", email, password, password, Role.ATTENDEE, "");
    }

    @Test
    void attendeeCanLoginAndOnlyHashIsStored() throws IOException {
        registerAttendee();
        var user = assertInstanceOf(Attendee.class, auth.login(email, password));
        assertEquals(AccountStatus.ACTIVE, user.getAccountStatus());
        String json = Files.readString(file);
        assertFalse(json.contains(password));
        assertTrue(json.contains("$2"));
        var reopened = new UserRepository(file);
        assertEquals(email, reopened.findById(user.getId()).getEmail());
        assertEquals(user.getId(), new AuthService(reopened).login(email, password).getId());
    }

    @Test
    void organizerCanLoginWithOrganization() throws IOException {
        auth.register("Organizer", email, password, password, Role.EVENT_ORGANIZER, "Cairo Events");
        var user = assertInstanceOf(EventOrganizer.class, auth.login(email, password));
        assertEquals("Cairo Events", user.getOrganizationName());
    }

    @Test
    void rejectsDuplicateEmail() throws IOException {
        registerAttendee();
        assertThrows(IllegalArgumentException.class, () ->
                auth.register("Another", " " + email + " ", password, password, Role.EVENT_ORGANIZER, "Events"));
        assertEquals("Student", auth.login(email, password).getFullName());
    }

    @Test
    void repositoryRejectsDuplicateEvenWhenServiceCheckIsSkipped() throws IOException {
        registerAttendee();
        String original = Files.readString(file);
        String hash = AuthService.hashPassword(password);
        Attendee duplicate = new Attendee("Other", "TEST@example.org", hash);
        assertThrows(IllegalArgumentException.class, () -> new UserRepository(file).save(duplicate, hash));
        assertEquals(original, Files.readString(file));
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
    void cannotRegisterAdministrator() throws IOException {
        reject("Student", email, password, password, Role.SYSTEM_ADMINISTRATOR);
        assertNull(users.findByEmail(email));
    }

    private void reject(String name, String address, String input, String confirmation, Role role) {
        assertThrows(IllegalArgumentException.class, () ->
                auth.register(name, address, input, confirmation, role, ""));
    }

    @Test
    void invalidDataIsNeverOverwritten() throws IOException {
        for (String broken : new String[]{"", "null", "[", "[{}]", "[1,]", "{}"}) {
            Files.writeString(file, broken);
            assertThrows(IOException.class, this::registerAttendee);
            assertEquals(broken, Files.readString(file));
        }
    }
}
