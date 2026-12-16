package entrada.service;

import at.favre.lib.crypto.bcrypt.BCrypt;
import entrada.enums.AccountStatus;
import entrada.enums.Role;
import entrada.model.user.Attendee;
import entrada.model.user.EventOrganizer;
import entrada.model.user.User;
import entrada.repository.UserRepository;

import java.nio.charset.StandardCharsets;
import java.sql.SQLException;

public class AuthService {
    private final UserRepository users;

    public AuthService(UserRepository users) {
        this.users = users;
    }

    public User login(String email, String password) throws SQLException {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            throw new IllegalArgumentException("Enter your email and password.");
        }
        email = validateEmail(email);

        User user = users.findByEmail(email);
        // bcrypt accepts at most 72 bytes. Never silently truncate a password.
        if (user == null || password.getBytes(StandardCharsets.UTF_8).length > 72
                || !user.matchesPassword(password)) {
            throw new IllegalArgumentException("Incorrect email or password.");
        }
        if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new IllegalArgumentException("This account is not active.");
        }
        return user;
    }

    public void register(String name, String email, String password, String confirmation,
                         Role role, String organization) throws SQLException {
        if (role != Role.ATTENDEE && role != Role.EVENT_ORGANIZER) {
            throw new IllegalArgumentException("Choose Attendee or Event Organizer.");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Enter your full name.");
        }
        if (role == Role.EVENT_ORGANIZER && (organization == null || organization.isBlank())) {
            throw new IllegalArgumentException("Enter your organization name.");
        }
        email = validateEmail(email);
        validatePassword(password, confirmation);
        if (users.findByEmail(email) != null) {
            throw new IllegalArgumentException("This email is already registered.");
        }

        String hash = hashPassword(password);
        User user = role == Role.ATTENDEE
                ? new Attendee(name, email, hash)
                : new EventOrganizer(name, email, hash, organization);
        users.save(user, hash);
    }

    static void validatePassword(String password, String confirmation) {
        if (password == null || password.isBlank() || confirmation == null || confirmation.isBlank()) {
            throw new IllegalArgumentException("Enter and confirm your password.");
        }
        if (!password.equals(confirmation)) {
            throw new IllegalArgumentException("Passwords do not match.");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Password exceeds the 72-byte limit.");
        }
    }

    static String hashPassword(String password) {
        return BCrypt.withDefaults().hashToString(12, password.toCharArray());
    }

    static String validateEmail(String email) {
        if (email == null || !email.strip().matches("[^\\s@]+@[^\\s@.]+(?:\\.[^\\s@.]+)+")) {
            throw new IllegalArgumentException("Enter a valid email address.");
        }
        return email.strip();
    }
}
