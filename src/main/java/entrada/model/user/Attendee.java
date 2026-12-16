package entrada.model.user;

import entrada.enums.AccountStatus;
import entrada.enums.Role;

import java.time.LocalDateTime;
import java.util.UUID;

public class Attendee extends User {
    public Attendee(UUID id, String fullName, String email, String passwordHash,
                    AccountStatus status, LocalDateTime createdAt) {
        super(id, fullName, email, passwordHash, Role.ATTENDEE, status, createdAt);
    }

    public Attendee(String fullName, String email, String passwordHash) {
        super(fullName, email, passwordHash, Role.ATTENDEE);
    }
}
