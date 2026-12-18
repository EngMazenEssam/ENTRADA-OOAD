package entrada.service;

import entrada.enums.BookingStatus;
import entrada.enums.EventCategory;
import entrada.enums.EventStatus;
import entrada.enums.PaymentStatus;
import entrada.enums.Role;
import entrada.enums.TicketStatus;
import entrada.model.booking.Booking;
import entrada.model.booking.Payment;
import entrada.model.event.Event;
import entrada.model.event.Venue;
import entrada.model.itinerary.SavedEvent;
import entrada.model.user.Attendee;
import entrada.model.user.User;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;

public class DashboardService {

    public int countUpcomingBookings(Attendee attendee, Collection<Booking> bookings, LocalDateTime now) {
        return getUpcomingBookings(attendee, bookings, now).size();
    }

    public int countSavedEvents(Attendee attendee, Collection<SavedEvent> savedEvents) {
        return (int) savedEvents.stream().filter(saved -> belongsTo(attendee, saved)).count();
    }

    public BigDecimal calculateTotalSpending(Attendee attendee, Collection<Payment> payments) {
        BigDecimal total = BigDecimal.ZERO;
        for (Payment payment : payments) {
            Booking booking = payment.getBooking();
            if (belongsTo(attendee, booking)
                    && booking.getStatus() == BookingStatus.CONFIRMED
                    && payment.getStatus() == PaymentStatus.COMPLETED) {
                total = total.add(payment.getAmount());
            }
        }
        return total;
    }

    public Map<Month, Integer> getMonthlyAttendance(Attendee attendee, Collection<Booking> bookings,
                                                      LocalDateTime now) {
        Map<Month, Integer> attendance = new EnumMap<>(Month.class);
        for (Month month : Month.values()) attendance.put(month, 0);
        Set<java.util.UUID> attendedEventIds = new HashSet<>();

        for (Booking booking : bookings) {
            Event event = booking.getEvent();
            if (belongsTo(attendee, booking)
                    && event.getStartDateTime().getYear() == now.getYear()
                    && hasUsedTicket(booking)
                    && attendedEventIds.add(event.getId())) {
                attendance.merge(event.getStartDateTime().getMonth(), 1, Integer::sum);
            }
        }
        return attendance;
    }

    public Map<EventCategory, Integer> getSavedEventsByCategory(Attendee attendee,
                                                                  Collection<SavedEvent> savedEvents) {
        Map<EventCategory, Integer> categories = new EnumMap<>(EventCategory.class);
        for (SavedEvent savedEvent : savedEvents) {
            if (belongsTo(attendee, savedEvent)) {
                categories.merge(savedEvent.getEvent().getCategory(), 1, Integer::sum);
            }
        }
        return categories;
    }

    public List<BookingSummary> getUpcomingBookings(Attendee attendee, Collection<Booking> bookings,
                                                      LocalDateTime now) {
        List<BookingSummary> summaries = new ArrayList<>();
        for (Booking booking : bookings) {
            if (belongsTo(attendee, booking)
                    && booking.getEvent().getStartDateTime().isAfter(now)
                    && booking.getStatus() != BookingStatus.CANCELLED
                    && booking.getStatus() != BookingStatus.EXPIRED) {
                summaries.add(new BookingSummary(booking.getEvent().getTitle(), booking.getEvent().getStartDateTime(),
                        booking.getStatus(), booking.getTotalAmount()));
            }
        }
        summaries.sort((first, second) -> first.eventDate().compareTo(second.eventDate()));
        return summaries;
    }

    public SystemStatistics getSystemStatistics(Collection<User> users, Collection<Event> events,
                                                Collection<Venue> venues, Collection<Booking> bookings) {
        Map<Role, Integer> usersByRole = new EnumMap<>(Role.class);
        for (Role role : Role.values()) usersByRole.put(role, 0);
        for (User user : users) usersByRole.merge(user.getRole(), 1, Integer::sum);

        Map<EventStatus, Integer> eventsByStatus = new EnumMap<>(EventStatus.class);
        for (EventStatus status : EventStatus.values()) eventsByStatus.put(status, 0);
        for (Event event : events) eventsByStatus.merge(event.getStatus(), 1, Integer::sum);

        return new SystemStatistics(users.size(), usersByRole.get(Role.ATTENDEE),
                usersByRole.get(Role.EVENT_ORGANIZER), events.size(), venues.size(), bookings.size(),
                usersByRole, eventsByStatus);
    }

    private boolean belongsTo(Attendee attendee, Booking booking) {
        return booking.getAttendee().getId().equals(attendee.getId());
    }

    private boolean belongsTo(Attendee attendee, SavedEvent savedEvent) {
        return savedEvent.getAttendee().getId().equals(attendee.getId());
    }

    private boolean hasUsedTicket(Booking booking) {
        return booking.getTickets().stream().anyMatch(ticket -> ticket.getStatus() == TicketStatus.USED);
    }

    public record BookingSummary(String eventName, LocalDateTime eventDate, BookingStatus status,
                                 BigDecimal totalPrice) {
    }

    public record SystemStatistics(int totalUsers, int totalAttendees, int totalOrganizers, int totalEvents,
                                   int registeredVenues, int totalBookings, Map<Role, Integer> usersByRole,
                                   Map<EventStatus, Integer> eventsByStatus) {
    }
}
