package entrada.navigation;

import entrada.enums.Role;

import java.util.Set;

/** Identifiers for application pages and the roles permitted to open them. */
public enum Page {
    LOGIN(),
    REGISTER(),
    RESET_PASSWORD(),

    HOME(Role.ATTENDEE, Role.EVENT_ORGANIZER, Role.SYSTEM_ADMINISTRATOR),

    ATTENDEE_DASHBOARD(Role.ATTENDEE),
    EXPLORE_EVENTS(Role.ATTENDEE),
    EVENT_DETAILS(Role.ATTENDEE, Role.EVENT_ORGANIZER),
    ITINERARY(Role.ATTENDEE),
    PROFILE(Role.ATTENDEE),

    ORGANIZER_DASHBOARD(Role.EVENT_ORGANIZER),
    MANAGE_EVENTS(Role.EVENT_ORGANIZER),
    CREATE_EVENT(Role.EVENT_ORGANIZER),
    EDIT_EVENT(Role.EVENT_ORGANIZER),
    CHECK_IN(Role.EVENT_ORGANIZER),

    ADMIN_DASHBOARD(Role.SYSTEM_ADMINISTRATOR),
    MANAGE_USERS(Role.SYSTEM_ADMINISTRATOR),
    MANAGE_VENUES(Role.SYSTEM_ADMINISTRATOR),

    CHECKOUT(Role.ATTENDEE),
    MY_BOOKINGS(Role.ATTENDEE),
    MY_TICKETS(Role.ATTENDEE),
    REFUND_DETAILS(Role.ATTENDEE);

    private final Set<Role> allowedRoles;

    Page(Role... allowedRoles) {
        this.allowedRoles = Set.of(allowedRoles);
    }

    public boolean isPublicPage() {
        return allowedRoles.isEmpty();
    }

    public boolean isAccessibleBy(Role role) {
        return role != null && allowedRoles.contains(role);
    }

    public Set<Role> getAllowedRoles() {
        return allowedRoles;
    }
}
