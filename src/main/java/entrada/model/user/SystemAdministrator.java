package entrada.model.user;

import entrada.enums.Role;

public class SystemAdministrator extends User {
    public SystemAdministrator(String fullName, String email, String passwordHash) {
        super(fullName, email, passwordHash, Role.SYSTEM_ADMINISTRATOR);
    }
}
