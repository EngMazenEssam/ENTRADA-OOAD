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
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.math.BigDecimal;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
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
    private static final Path EVENTS_FILE = Path.of("src/main/resources/data/events.json");
    private static final Path SAVED_EVENTS_FILE = Path.of("src/main/resources/data/saved_events.json");
    private static final Path USERS_FILE = Path.of("data/users.json");

    /** Reads the existing JSON records without changing their schema or contents. */
    public AttendeeStatistics getAttendeeStatistics(java.util.UUID attendeeId, LocalDateTime now) {
        int upcoming = 0;
        BigDecimal spending = BigDecimal.ZERO;
        Map<Month, Integer> attendance = new EnumMap<>(Month.class);
        for (Month month : Month.values()) attendance.put(month, 0);
        Set<java.util.UUID> attendedEvents = new HashSet<>();
        Map<String, EventCategory> categoriesByEvent = new java.util.HashMap<>();

        for (JsonElement element : readArray(EVENTS_FILE)) {
            JsonObject event = element.getAsJsonObject();
            java.util.UUID eventId = java.util.UUID.fromString(event.get("id").getAsString());
            LocalDateTime start = LocalDateTime.parse(event.get("startDateTime").getAsString());
            EventCategory category = EventCategory.valueOf(event.get("category").getAsString());
            categoriesByEvent.put(eventId.toString(), category);
            if (!event.has("bookings")) continue;
            for (JsonElement bookingElement : event.getAsJsonArray("bookings")) {
                JsonObject booking = bookingElement.getAsJsonObject();
                if (!attendeeId.toString().equals(booking.get("attendeeId").getAsString())) continue;
                String status = booking.get("status").getAsString();
                if (start.isAfter(now) && ("CONFIRMED".equals(status) || "PENDING".equals(status))) upcoming++;
                if ("CONFIRMED".equals(status) && booking.has("payment")) {
                    JsonObject payment = booking.getAsJsonObject("payment");
                    if ("COMPLETED".equals(payment.get("status").getAsString()))
                        spending = spending.add(payment.get("amount").getAsBigDecimal());
                }
                boolean used = booking.has("tickets") && java.util.stream.StreamSupport.stream(
                        booking.getAsJsonArray("tickets").spliterator(), false)
                        .anyMatch(ticket -> "USED".equals(ticket.getAsJsonObject().get("status").getAsString()));
                if (used && !start.isAfter(now) && start.getYear() == now.getYear() && attendedEvents.add(eventId))
                    attendance.merge(start.getMonth(), 1, Integer::sum);
            }
        }
        Map<EventCategory, Integer> savedByCategory = new EnumMap<>(EventCategory.class);
        int saved = 0;
        for (JsonElement element : readArray(SAVED_EVENTS_FILE)) {
            JsonObject entry = element.getAsJsonObject();
            if (attendeeId.toString().equals(entry.get("attendeeId").getAsString())) {
                saved++;
                EventCategory category = categoriesByEvent.get(entry.get("eventId").getAsString());
                if (category != null) savedByCategory.merge(category, 1, Integer::sum);
            }
        }
        return new AttendeeStatistics(upcoming, saved, spending, attendance, savedByCategory);
    }

    public JsonSystemStatistics getSystemStatisticsFromStorage() {
        Map<Role, Integer> roles = new EnumMap<>(Role.class);
        for (Role role : Role.values()) roles.put(role, 0);
        for (JsonElement element : readArray(USERS_FILE)) {
            Role role = Role.valueOf(element.getAsJsonObject().get("role").getAsString());
            roles.merge(role, 1, Integer::sum);
        }
        Map<EventStatus, Integer> statuses = new EnumMap<>(EventStatus.class);
        for (EventStatus status : EventStatus.values()) statuses.put(status, 0);
        Set<String> venues = new HashSet<>();
        int bookings = 0, events = 0;
        for (JsonElement element : readArray(EVENTS_FILE)) {
            JsonObject event = element.getAsJsonObject(); events++;
            statuses.merge(EventStatus.valueOf(event.get("status").getAsString()), 1, Integer::sum);
            if (event.has("venue")) {
                JsonObject venue = event.getAsJsonObject("venue");
                String key = venue.has("id") ? venue.get("id").getAsString()
                        : venue.get("name").getAsString() + "|" + venue.get("address").getAsString();
                venues.add(key);
            }
            if (event.has("bookings")) bookings += event.getAsJsonArray("bookings").size();
        }
        return new JsonSystemStatistics(roles.values().stream().mapToInt(Integer::intValue).sum(),
                roles.get(Role.ATTENDEE), roles.get(Role.EVENT_ORGANIZER), events, venues.size(), bookings, roles, statuses);
    }

    private JsonArray readArray(Path file) {
        try {
            if (Files.notExists(file)) return new JsonArray();
            JsonElement parsed = JsonParser.parseString(Files.readString(file));
            return parsed.isJsonArray() ? parsed.getAsJsonArray() : new JsonArray();
        } catch (IOException | RuntimeException exception) {
            throw new IllegalStateException("Could not read dashboard data.", exception);
        }
    }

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

    public record AttendeeStatistics(int upcomingBookings, int savedEvents, BigDecimal totalSpending,
                                     Map<Month, Integer> monthlyAttendance,
                                     Map<EventCategory, Integer> savedEventsByCategory) { }
    public record JsonSystemStatistics(int totalUsers, int totalAttendees, int totalOrganizers, int totalEvents,
                                      int registeredVenues, int totalBookings, Map<Role, Integer> usersByRole,
                                      Map<EventStatus, Integer> eventsByStatus) { }
}
