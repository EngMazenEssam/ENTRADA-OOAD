package entrada.model.user;

import entrada.enums.Role;

public class EventOrganizer extends User {
    private String organizationName;

    public EventOrganizer(String fullName, String email, String passwordHash, String organizationName) {
        super(fullName, email, passwordHash, Role.EVENT_ORGANIZER);
        this.organizationName = requireText(organizationName, "Organization name");
    }
    public String getOrganizationName() { return organizationName; }
    public void setOrganizationName(String organizationName) { this.organizationName = requireText(organizationName, "Organization name"); }
}
