package entrada.model.user;

import entrada.enums.AccountStatus;
import entrada.enums.Role;

import java.time.LocalDateTime;
import java.util.UUID;

public class EventOrganizer extends User {
    public EventOrganizer(UUID id, String fullName, String email, String passwordHash,
                          AccountStatus status, LocalDateTime createdAt, String organizationName) {
        super(id, fullName, email, passwordHash, Role.EVENT_ORGANIZER, status, createdAt);
        setOrganizationName(organizationName);
    }

    private String organizationName;

    public EventOrganizer(String fullName, String email, String passwordHash, String organizationName) {
        super(fullName, email, passwordHash, Role.EVENT_ORGANIZER);
        this.organizationName = requireText(organizationName, "Organization name");
    }
    public String getOrganizationName() { return organizationName; }
    public void setOrganizationName(String organizationName) { this.organizationName = requireText(organizationName, "Organization name"); }
}
