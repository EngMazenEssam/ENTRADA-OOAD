package entrada.controller.attendee;

import entrada.model.booking.Booking;
import entrada.model.booking.Payment;
import entrada.model.itinerary.SavedEvent;
import entrada.model.user.Attendee;
import entrada.service.DashboardService;
import entrada.session.UserSession;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class AttendeeDashboardController {
    private final UserSession userSession;
    private final DashboardService dashboardService;
    private final List<Booking> bookings;
    private final List<Payment> payments;
    private final List<SavedEvent> savedEvents;

    public AttendeeDashboardController(UserSession userSession, DashboardService dashboardService,
                                       Collection<Booking> bookings, Collection<Payment> payments,
                                       Collection<SavedEvent> savedEvents) {
        this.userSession = Objects.requireNonNull(userSession, "User session is required");
        this.dashboardService = Objects.requireNonNull(dashboardService, "Dashboard service is required");
        this.bookings = List.copyOf(bookings);
        this.payments = List.copyOf(payments);
        this.savedEvents = List.copyOf(savedEvents);
    }

    public boolean isAttendeeSession() {
        return userSession.getCurrentUser() instanceof Attendee;
    }

    public int getUpcomingBookingCount() {
        return dashboardService.countUpcomingBookings(currentAttendee(), bookings, LocalDateTime.now());
    }

    public int getSavedEventCount() {
        return dashboardService.countSavedEvents(currentAttendee(), savedEvents);
    }

    public BigDecimal getTotalSpending() {
        return dashboardService.calculateTotalSpending(currentAttendee(), payments);
    }

    public Map<Month, Integer> getMonthlyAttendance() {
        return dashboardService.getMonthlyAttendance(currentAttendee(), bookings, LocalDateTime.now());
    }

    public Map<entrada.enums.EventCategory, Integer> getSavedEventsByCategory() {
        return dashboardService.getSavedEventsByCategory(currentAttendee(), savedEvents);
    }

    public List<DashboardService.BookingSummary> getUpcomingBookings() {
        return dashboardService.getUpcomingBookings(currentAttendee(), bookings, LocalDateTime.now());
    }

    private Attendee currentAttendee() {
        if (!isAttendeeSession()) throw new IllegalStateException("An attendee session is required");
        return (Attendee) userSession.getCurrentUser();
    }
}
