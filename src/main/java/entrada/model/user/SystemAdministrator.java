package entrada.model.user;

import entrada.enums.AccountStatus;
import entrada.enums.Role;

import java.time.LocalDateTime;
import java.util.UUID;

public class SystemAdministrator extends User {
    public SystemAdministrator(UUID id, String fullName, String email, String passwordHash,
                               AccountStatus status, LocalDateTime createdAt) {
        super(id, fullName, email, passwordHash, Role.SYSTEM_ADMINISTRATOR, status, createdAt);
    }

    public SystemAdministrator(String fullName, String email, String passwordHash) {
        super(fullName, email, passwordHash, Role.SYSTEM_ADMINISTRATOR);
    }
}
