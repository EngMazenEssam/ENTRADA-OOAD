package entrada.model.user;

import at.favre.lib.crypto.bcrypt.BCrypt;
import entrada.enums.AccountStatus;
import entrada.enums.Role;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/** Base user record. Password hashes deliberately have no public getter. */
public abstract class User {
    private final UUID id;
    private String fullName;
    private String email;
    private String passwordHash;
    private final Role role;
    private AccountStatus accountStatus;
    private final LocalDateTime createdAt;

    protected User(String fullName, String email, String passwordHash, Role role) {
        this(UUID.randomUUID(), fullName, email, passwordHash, role, AccountStatus.ACTIVE, LocalDateTime.now());
    }

    protected User(UUID id, String fullName, String email, String passwordHash, Role role,
                   AccountStatus status, LocalDateTime createdAt) {
        this.id = Objects.requireNonNull(id);
        this.fullName = requireText(fullName, "Full name");
        this.email = requireText(email, "Email");
        this.passwordHash = requireText(passwordHash, "Password hash");
        this.role = Objects.requireNonNull(role, "Role is required");
        this.accountStatus = Objects.requireNonNull(status);
        this.createdAt = Objects.requireNonNull(createdAt);
    }

    public boolean matchesPassword(String password) {
        return BCrypt.verifyer().verify(password.toCharArray(), passwordHash).verified;
    }

    public UUID getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public Role getRole() { return role; }
    public AccountStatus getAccountStatus() { return accountStatus; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setFullName(String fullName) { this.fullName = requireText(fullName, "Full name"); }
    public void setEmail(String email) { this.email = requireText(email, "Email"); }
    public void changePasswordHash(String passwordHash) { this.passwordHash = requireText(passwordHash, "Password hash"); }
    public void suspend() { accountStatus = AccountStatus.SUSPENDED; }
    public void activate() { accountStatus = AccountStatus.ACTIVE; }
    public void deactivate() { accountStatus = AccountStatus.DEACTIVATED; }

    protected static String requireText(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required");
        return value.trim();
    }

    @Override public String toString() {
        return "User{id=" + id + ", fullName='" + fullName + "', email='" + email + "', role=" + role + "}";
    }
}
