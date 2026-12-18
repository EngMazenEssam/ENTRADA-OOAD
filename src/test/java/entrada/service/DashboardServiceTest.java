package entrada.service;

import entrada.enums.EventCategory;
import entrada.enums.PaymentMethod;
import entrada.model.booking.Booking;
import entrada.model.booking.Payment;
import entrada.model.event.Event;
import entrada.model.event.TicketTier;
import entrada.model.event.Venue;
import entrada.model.itinerary.SavedEvent;
import entrada.model.user.Attendee;
import entrada.model.user.EventOrganizer;
import entrada.model.user.SystemAdministrator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DashboardServiceTest {
    private final DashboardService service = new DashboardService();

    @Test
    void attendeeStatisticsUseOnlyCurrentAttendeeAndEligibleBookings() {
        Attendee attendee = new Attendee("Ada", "ada@example.com", "hash");
        Attendee otherAttendee = new Attendee("Omar", "omar@example.com", "hash");
        Event past = event("Past Event", EventCategory.CONFERENCE, LocalDateTime.of(2026, 3, 10, 10, 0));
        Event future = event("Future Event", EventCategory.WORKSHOP, LocalDateTime.of(2026, 7, 10, 10, 0));
        Event previousYear = event("Previous Year Event", EventCategory.CONFERENCE,
                LocalDateTime.of(2025, 3, 10, 10, 0));
        Booking paidPastBooking = confirmedBooking(attendee, past);
        Booking duplicatePastBooking = confirmedBooking(attendee, past);
        Booking futureBooking = confirmedBooking(attendee, future);
        Booking previousYearBooking = confirmedBooking(attendee, previousYear);
        Booking otherBooking = confirmedBooking(otherAttendee, future);
        paidPastBooking.getTickets().getFirst().markUsed();
        duplicatePastBooking.getTickets().getFirst().markUsed();
        previousYearBooking.getTickets().getFirst().markUsed();
        Payment completedPayment = new Payment(paidPastBooking, paidPastBooking.getTotalAmount(), PaymentMethod.CARD);
        completedPayment.complete();

        LocalDateTime now = LocalDateTime.of(2026, 6, 1, 12, 0);
        assertEquals(1, service.countUpcomingBookings(attendee, List.of(futureBooking, otherBooking), now));
        assertEquals(new BigDecimal("50"), service.calculateTotalSpending(attendee, List.of(completedPayment)));
        assertEquals(1, service.getMonthlyAttendance(attendee,
                List.of(paidPastBooking, duplicatePastBooking, previousYearBooking, futureBooking), now).get(Month.MARCH));
        assertEquals(0, service.getMonthlyAttendance(attendee, List.of(futureBooking), now).get(Month.JULY));
        assertEquals(1, service.countSavedEvents(attendee, List.of(new SavedEvent(attendee, future),
                new SavedEvent(otherAttendee, past))));
        assertEquals(1, service.getSavedEventsByCategory(attendee, List.of(new SavedEvent(attendee, future))).get(EventCategory.WORKSHOP));
    }

    @Test
    void systemStatisticsCountSuppliedModels() {
        Attendee attendee = new Attendee("Ada", "ada@example.com", "hash");
        EventOrganizer organizer = new EventOrganizer("Omar", "omar@example.com", "hash", "Events Co.");
        SystemAdministrator administrator = new SystemAdministrator("Salma", "salma@example.com", "hash");
        Venue venue = new Venue("Hall", "Campus", 100);
        Event event = new Event("Draft", "Description", EventCategory.OTHER,
                LocalDateTime.of(2026, 7, 1, 10, 0), LocalDateTime.of(2026, 7, 1, 11, 0), organizer, venue);

        DashboardService.SystemStatistics statistics = service.getSystemStatistics(
                List.of(attendee, organizer, administrator), List.of(event), List.of(venue), List.of());

        assertEquals(3, statistics.totalUsers());
        assertEquals(1, statistics.totalAttendees());
        assertEquals(1, statistics.totalOrganizers());
        assertEquals(1, statistics.eventsByStatus().get(entrada.enums.EventStatus.DRAFT));
    }

    private Event event(String title, EventCategory category, LocalDateTime start) {
        EventOrganizer organizer = new EventOrganizer("Organizer", title + "@example.com", "hash", "Events Co.");
        Event event = new Event(title, "Description", category, start, start.plusHours(2), organizer,
                new Venue("Hall", "Campus", 100));
        event.addTicketTier(new TicketTier("General", new BigDecimal("50"), 10));
        event.publish();
        return event;
    }

    private Booking confirmedBooking(Attendee attendee, Event event) {
        Booking booking = new Booking(attendee, event);
        booking.issueTickets(event.getTicketTiers().getFirst(), 1);
        booking.confirm();
        return booking;
    }
}
