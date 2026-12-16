package entrada.model.user;

import entrada.enums.Role;

public class Attendee extends User {
    public Attendee(String fullName, String email, String passwordHash) {
        super(fullName, email, passwordHash, Role.ATTENDEE);
    }
}
