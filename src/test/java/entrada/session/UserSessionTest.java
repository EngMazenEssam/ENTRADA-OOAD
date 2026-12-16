package entrada.session;

import entrada.enums.Role;
import entrada.model.user.Attendee;
import entrada.model.user.EventOrganizer;
import entrada.model.user.SystemAdministrator;
import entrada.navigation.Page;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserSessionTest {
    @Test
    void sessionStoresCurrentUserAndLogsOut() {
        UserSession session = new UserSession();
        Attendee attendee = new Attendee("Ada", "ada@example.com", "hash");

        assertFalse(session.isAuthenticated());
        session.setCurrentUser(attendee);

        assertTrue(session.isAuthenticated());
        assertSame(attendee, session.getCurrentUser());
        assertTrue(session.hasRole(Role.ATTENDEE));

        session.logout();

        assertFalse(session.isAuthenticated());
        assertNull(session.getCurrentUser());
    }

    @Test
    void sessionRestrictsProtectedPagesByRoleAndAccountStatus() {
        UserSession session = new UserSession();
        Attendee attendee = new Attendee("Ada", "ada@example.com", "hash");
        EventOrganizer organizer = new EventOrganizer("Omar", "omar@example.com", "hash", "Entrada Club");
        SystemAdministrator administrator = new SystemAdministrator("Salma", "salma@example.com", "hash");

        assertTrue(session.canAccess(Page.LOGIN));
        assertFalse(session.canAccess(Page.ATTENDEE_DASHBOARD));

        session.setCurrentUser(attendee);
        assertTrue(session.canAccess(Page.CHECKOUT));
        assertFalse(session.canAccess(Page.MANAGE_EVENTS));

        session.setCurrentUser(organizer);
        assertTrue(session.canAccess(Page.MANAGE_EVENTS));
        assertFalse(session.canAccess(Page.ADMIN_DASHBOARD));

        session.setCurrentUser(administrator);
        assertTrue(session.canAccess(Page.MANAGE_USERS));
        assertFalse(session.canAccess(Page.MY_TICKETS));

        administrator.suspend();
        assertFalse(session.canAccess(Page.MANAGE_USERS));
    }
}
