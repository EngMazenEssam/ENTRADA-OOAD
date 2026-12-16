package entrada.service;

import entrada.model.user.User;
import entrada.navigation.Page;
import entrada.repository.UserRepository;
import entrada.session.UserSession;

import java.nio.charset.StandardCharsets;
import java.sql.SQLException;

public class UserService {
    private final UserRepository users;
    private final UserSession session;

    public UserService(UserRepository users, UserSession session) {
        this.users = users;
        this.session = session;
    }

    private User currentAttendee() {
        if (!session.canAccess(Page.PROFILE)) {
            throw new IllegalStateException("Sign in as an attendee to access your profile.");
        }
        return session.getCurrentUser();
    }

    public void updateProfile(String name, String email) throws SQLException {
        User user = currentAttendee();
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Enter your full name.");
        }
        name = name.strip();
        email = AuthService.validateEmail(email);
        User owner = users.findByEmail(email);
        if (owner != null && !owner.getId().equals(user.getId())) {
            throw new IllegalArgumentException("This email is already registered.");
        }

        users.updateProfile(user.getId(), name, email);
        // The session holds this user. Update it only after the database write succeeds.
        user.setFullName(name);
        user.setEmail(email);
    }

    public void changePassword(String current, String password, String confirmation) throws SQLException {
        User user = currentAttendee();
        User stored = users.findByEmail(user.getEmail());
        if (stored == null || !stored.getId().equals(user.getId()) || current == null || current.isBlank()
                || current.getBytes(StandardCharsets.UTF_8).length > 72 || !stored.matchesPassword(current)) {
            throw new IllegalArgumentException("Incorrect current password.");
        }
        AuthService.validatePassword(password, confirmation);
        String hash = AuthService.hashPassword(password);
        users.updatePassword(user.getId(), hash);
        user.changePasswordHash(hash);
    }
}
