package entrada.model;

import entrada.enums.EventCategory;
import entrada.enums.Role;
import entrada.model.booking.Booking;
import entrada.model.event.Event;
import entrada.model.event.TicketTier;
import entrada.model.event.Venue;
import entrada.model.user.Attendee;
import entrada.model.user.EventOrganizer;
import entrada.model.user.SystemAdministrator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DomainModelTest {
    @Test
    void specializedUsersInheritFromUserAndHaveTheirRoles() {
        Attendee attendee = new Attendee("Ada", "ada@example.com", "hash");
        EventOrganizer organizer = new EventOrganizer("Omar", "omar@example.com", "hash", "Entrada Club");
        SystemAdministrator administrator = new SystemAdministrator("Salma", "salma@example.com", "hash");

        assertTrue(attendee instanceof entrada.model.user.User);
        assertEquals(Role.EVENT_ORGANIZER, organizer.getRole());
        assertEquals(Role.SYSTEM_ADMINISTRATOR, administrator.getRole());
    }

    @Test
    void ticketInventoryCannotBecomeNegative() {
        TicketTier tier = new TicketTier("General", new BigDecimal("150.00"), 2);
        tier.reserve(2);

        assertEquals(0, tier.getAvailableQuantity());
        assertThrows(IllegalStateException.class, () -> tier.reserve(1));
        assertThrows(IllegalArgumentException.class, () -> tier.reserve(0));
    }

    @Test
    void eventRejectsInvalidDateRange() {
        LocalDateTime start = LocalDateTime.of(2027, 1, 10, 18, 0);
        EventOrganizer organizer = new EventOrganizer("Omar", "omar@example.com", "hash", "Entrada Club");
        Venue venue = new Venue("Hall A", "Campus", 100);

        assertThrows(IllegalArgumentException.class, () -> new Event("Talk", "A talk", EventCategory.CONFERENCE,
                start, start, organizer, venue));
    }

    @Test
    void bookingTotalIsTheSumOfIssuedTicketTiers() {
        Event event = eventWithTier();
        TicketTier general = event.getTicketTiers().getFirst();
        Booking booking = new Booking(new Attendee("Ada", "ada@example.com", "hash"), event);

        booking.issueTickets(general, 2);

        assertEquals(new BigDecimal("300.00"), booking.getTotalAmount());
        assertEquals(3, general.getAvailableQuantity());
    }

    private Event eventWithTier() {
        EventOrganizer organizer = new EventOrganizer("Omar", "omar@example.com", "hash", "Entrada Club");
        Event event = new Event("Talk", "A talk", EventCategory.CONFERENCE,
                LocalDateTime.of(2027, 1, 10, 18, 0), LocalDateTime.of(2027, 1, 10, 20, 0),
                organizer, new Venue("Hall A", "Campus", 100));
        event.addTicketTier(new TicketTier("General", new BigDecimal("150.00"), 5));
        return event;
    }
}
