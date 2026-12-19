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
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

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
            UUID eventId = UUID.fromString(event.get("id").getAsString());
            LocalDateTime start = LocalDateTime.parse(event.get("startDateTime").getAsString());
            EventCategory category = EventCategory.valueOf(event.get("category").getAsString());
            String eventStatus = event.has("status") ? event.get("status").getAsString() : "PUBLISHED";
            categoriesByEvent.put(eventId.toString(), category);
            if (!event.has("bookings")) continue;
            for (JsonElement bookingElement : event.getAsJsonArray("bookings")) {
                JsonObject booking = bookingElement.getAsJsonObject();
                if (!attendeeId.toString().equals(booking.get("attendeeId").getAsString())) continue;
                String status = booking.get("status").getAsString();
                if ("PUBLISHED".equals(eventStatus) && isUpcoming(status, start, now, booking)) upcoming++;
                if ("CONFIRMED".equals(status) && booking.has("payment")) {
                    JsonObject payment = booking.getAsJsonObject("payment");
                    if ("COMPLETED".equals(payment.get("status").getAsString()))
                        spending = spending.add(payment.get("amount").getAsBigDecimal());
                }
                boolean used = booking.has("tickets") && java.util.stream.StreamSupport.stream(
                        booking.getAsJsonArray("tickets").spliterator(), false)
                        .anyMatch(ticket -> "USED".equals(ticket.getAsJsonObject().get("status").getAsString()));
                boolean attended = "CONFIRMED".equals(status) || used;
                if (!"CANCELLED".equals(eventStatus) && attended
                        && start.getYear() == now.getYear() && attendedEvents.add(eventId))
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

    public OrganizerStatistics getOrganizerStatistics(UUID organizerId, LocalDateTime now) {
        Map<Month, Integer> monthlyCreated = emptyMonthCounts();
        Map<EventCategory, Integer> eventsByCategory = emptyCategoryCounts();
        int totalEvents = 0;
        int publishedEvents = 0;
        int ticketsSold = 0;
        BigDecimal revenue = BigDecimal.ZERO;

        if (organizerId != null) {
            for (JsonElement element : readArray(EVENTS_FILE)) {
                JsonObject event = element.getAsJsonObject();
                if (!belongsToOrganizer(event, organizerId)) {
                    continue;
                }
                totalEvents++;
                if (readEventStatus(event) == EventStatus.PUBLISHED) {
                    publishedEvents++;
                }
                if (event.has("category")) {
                    eventsByCategory.merge(EventCategory.valueOf(event.get("category").getAsString()), 1, Integer::sum);
                }
                LocalDateTime created = eventCreationTime(event);
                if (created != null && created.getYear() == now.getYear()) {
                    monthlyCreated.merge(created.getMonth(), 1, Integer::sum);
                }
                EventSummary summary = readEventSummary(event);
                ticketsSold += summary.ticketsSold();
                revenue = revenue.add(summary.revenue());
            }
        }
        return new OrganizerStatistics(totalEvents, publishedEvents, ticketsSold, revenue,
                monthlyCreated, eventsByCategory);
    }

    public List<OrganizerEventSummary> getOrganizerEventSummariesFromStorage(UUID organizerId) {
        if (organizerId == null) {
            return List.of();
        }
        List<OrganizerEventSummary> summaries = new ArrayList<>();
        for (JsonElement element : readArray(EVENTS_FILE)) {
            JsonObject event = element.getAsJsonObject();
            if (belongsToOrganizer(event, organizerId)) {
                summaries.add(toOrganizerSummary(readEventSummary(event)));
            }
        }
        summaries.sort(Comparator.comparing(OrganizerEventSummary::eventDate,
                Comparator.nullsLast(Comparator.naturalOrder())));
        return summaries;
    }

    private boolean belongsToOrganizer(JsonObject event, UUID organizerId) {
        return event.has("organizerId")
                && organizerId.toString().equals(event.get("organizerId").getAsString());
    }

    private Map<Month, Integer> emptyMonthCounts() {
        Map<Month, Integer> months = new EnumMap<>(Month.class);
        for (Month month : Month.values()) months.put(month, 0);
        return months;
    }

    private Map<EventCategory, Integer> emptyCategoryCounts() {
        Map<EventCategory, Integer> categories = new EnumMap<>(EventCategory.class);
        for (EventCategory category : EventCategory.values()) categories.put(category, 0);
        return categories;
    }

    private LocalDateTime eventCreationTime(JsonObject event) {
        LocalDateTime created = parseDateTime(event, "createdAt");
        return created != null ? created : parseDateTime(event, "startDateTime");
    }

    private OrganizerEventSummary toOrganizerSummary(EventSummary summary) {
        return new OrganizerEventSummary(summary.eventId(), summary.title(), summary.startDateTime(),
                summary.venueName(), summary.status(), summary.category(), summary.capacity(),
                summary.ticketsSold(), summary.revenue());
    }

    private EventSummary readEventSummary(JsonObject event) {
        UUID eventId = event.has("id") ? UUID.fromString(event.get("id").getAsString()) : null;
        String title = event.has("title") ? event.get("title").getAsString() : "Event";
        LocalDateTime start = parseDateTime(event, "startDateTime");
        EventStatus status = readEventStatus(event);
        EventCategory category = readEventCategory(event);
        VenueSummary venue = readVenueSummary(event);
        BookingMetrics metrics = readBookingMetrics(event);
        return new EventSummary(eventId, title, start, venue.name(), status, category, venue.capacity(),
                metrics.ticketsSold(), metrics.revenue());
    }

    private EventStatus readEventStatus(JsonObject event) {
        return event.has("status") ? EventStatus.valueOf(event.get("status").getAsString()) : EventStatus.DRAFT;
    }

    private EventCategory readEventCategory(JsonObject event) {
        return event.has("category") ? EventCategory.valueOf(event.get("category").getAsString())
                : EventCategory.OTHER;
    }

    private VenueSummary readVenueSummary(JsonObject event) {
        if (!event.has("venue") || !event.get("venue").isJsonObject()) {
            return new VenueSummary("", 0);
        }
        JsonObject venue = event.getAsJsonObject("venue");
        String name = venue.has("name") ? venue.get("name").getAsString() : "";
        int capacity = venue.has("capacity") ? venue.get("capacity").getAsInt() : 0;
        return new VenueSummary(name, capacity);
    }

    private BookingMetrics readBookingMetrics(JsonObject event) {
        int ticketsSold = 0;
        BigDecimal revenue = BigDecimal.ZERO;
        if (!event.has("bookings")) {
            return new BookingMetrics(ticketsSold, revenue);
        }
        for (JsonElement bookingElement : event.getAsJsonArray("bookings")) {
            JsonObject booking = bookingElement.getAsJsonObject();
            if (!"CONFIRMED".equals(bookingStatus(booking))) {
                continue;
            }
            ticketsSold += confirmedTicketCount(booking);
            revenue = revenue.add(completedPaymentAmount(booking));
        }
        return new BookingMetrics(ticketsSold, revenue);
    }

    private String bookingStatus(JsonObject booking) {
        return booking.has("status") ? booking.get("status").getAsString() : "";
    }

    private int confirmedTicketCount(JsonObject booking) {
        if (!booking.has("tickets")) {
            return 0;
        }
        int count = 0;
        for (JsonElement ticketElement : booking.getAsJsonArray("tickets")) {
            JsonObject ticket = ticketElement.getAsJsonObject();
            String status = ticket.has("status") ? ticket.get("status").getAsString() : "VALID";
            if ("VALID".equals(status) || "USED".equals(status)) {
                count++;
            }
        }
        return count;
    }

    private BigDecimal completedPaymentAmount(JsonObject booking) {
        if (!booking.has("payment") || !booking.get("payment").isJsonObject()) {
            return BigDecimal.ZERO;
        }
        JsonObject payment = booking.getAsJsonObject("payment");
        String status = payment.has("status") ? payment.get("status").getAsString() : "";
        if (!"COMPLETED".equals(status) || !payment.has("amount")) {
            return BigDecimal.ZERO;
        }
        return payment.get("amount").getAsBigDecimal();
    }

    private LocalDateTime parseDateTime(JsonObject object, String field) {
        if (!object.has(field)) return null;
        try {
            return LocalDateTime.parse(object.get(field).getAsString());
        } catch (RuntimeException exception) {
            return null;
        }
    }

    private record VenueSummary(String name, int capacity) { }

    private record BookingMetrics(int ticketsSold, BigDecimal revenue) { }

    private record EventSummary(UUID eventId, String title, LocalDateTime startDateTime, String venueName,
                                EventStatus status, EventCategory category, int capacity,
                                int ticketsSold, BigDecimal revenue) { }

    public List<UpcomingBooking> getUpcomingBookingsFromStorage(UUID attendeeId, LocalDateTime now) {
        if (attendeeId == null) {
            return List.of();
        }
        List<UpcomingBooking> summaries = new ArrayList<>();
        for (JsonElement element : readArray(EVENTS_FILE)) {
            JsonObject event = element.getAsJsonObject();
            String eventStatus = event.has("status") ? event.get("status").getAsString() : "PUBLISHED";
            if (!"PUBLISHED".equals(eventStatus) || !event.has("bookings")
                    || !event.has("startDateTime") || !event.has("id")) {
                continue;
            }
            LocalDateTime start;
            try {
                start = LocalDateTime.parse(event.get("startDateTime").getAsString());
            } catch (RuntimeException exception) {
                continue;
            }
            if (!start.isAfter(now)) {
                continue;
            }
            String title = event.has("title") ? event.get("title").getAsString() : "Event";
            Map<String, String> tierNames = new HashMap<>();
            if (event.has("ticketTiers")) {
                for (JsonElement tierElement : event.getAsJsonArray("ticketTiers")) {
                    JsonObject tier = tierElement.getAsJsonObject();
                    if (tier.has("id") && tier.has("name")) {
                        tierNames.put(tier.get("id").getAsString(), tier.get("name").getAsString());
                    }
                }
            }
            for (JsonElement bookingElement : event.getAsJsonArray("bookings")) {
                JsonObject booking = bookingElement.getAsJsonObject();
                if (!booking.has("attendeeId") || !booking.has("id") || !booking.has("status")) {
                    continue;
                }
                if (!attendeeId.toString().equals(booking.get("attendeeId").getAsString())) {
                    continue;
                }
                String statusValue = booking.get("status").getAsString();
                if (!isUpcoming(statusValue, start, now, booking)) {
                    continue;
                }
                BookingStatus status;
                UUID bookingId;
                try {
                    status = BookingStatus.valueOf(statusValue);
                    bookingId = UUID.fromString(booking.get("id").getAsString());
                } catch (RuntimeException exception) {
                    continue;
                }
                BigDecimal total = booking.has("total")
                        ? booking.get("total").getAsBigDecimal() : BigDecimal.ZERO;
                String tierId = booking.has("tierId") ? booking.get("tierId").getAsString() : "";
                String tierName = tierNames.getOrDefault(tierId, "Ticket");
                List<String> ticketIds = new ArrayList<>();
                if (booking.has("tickets")) {
                    for (JsonElement ticketElement : booking.getAsJsonArray("tickets")) {
                        JsonObject ticket = ticketElement.getAsJsonObject();
                        if (ticket.has("id")) {
                            ticketIds.add(ticket.get("id").getAsString());
                        }
                    }
                }
                summaries.add(new UpcomingBooking(bookingId, title, start, status, total,
                        tierName, ticketIds.size(), ticketIds));
            }
        }
        summaries.sort(Comparator.comparing(UpcomingBooking::eventDate));
        return summaries;
    }

    private boolean isUpcoming(String bookingStatus, LocalDateTime start, LocalDateTime now,
                               JsonObject booking) {
        if (start == null || !start.isAfter(now)) {
            return false;
        }
        if ("CONFIRMED".equals(bookingStatus)) {
            return true;
        }
        if (!"PENDING".equals(bookingStatus)) {
            return false;
        }
        if (booking.has("expiresAt")) {
            try {
                Instant deadline = Instant.parse(booking.get("expiresAt").getAsString());
                if (!deadline.isAfter(now.atZone(ZoneId.systemDefault()).toInstant())) {
                    return false;
                }
            } catch (RuntimeException ignored) {
                // Treat an unreadable deadline as active; the repository will release it.
            }
        }
        return true;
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
                    && !event.getStartDateTime().isAfter(now)
                    && (booking.getStatus() == BookingStatus.CONFIRMED || hasUsedTicket(booking))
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

    public record UpcomingBooking(UUID bookingId, String eventName, LocalDateTime eventDate,
                                  BookingStatus status, BigDecimal totalPrice,
                                  String tierName, int quantity, List<String> ticketIds) {
        public UpcomingBooking {
            ticketIds = ticketIds == null ? List.of() : List.copyOf(ticketIds);
        }

        public String qrValue() {
            return ticketIds.isEmpty() ? String.valueOf(bookingId) : ticketIds.getFirst();
        }
    }

    public record SystemStatistics(int totalUsers, int totalAttendees, int totalOrganizers, int totalEvents,
                                   int registeredVenues, int totalBookings, Map<Role, Integer> usersByRole,
                                   Map<EventStatus, Integer> eventsByStatus) {
    }

    public record AttendeeStatistics(int upcomingBookings, int savedEvents, BigDecimal totalSpending,
                                     Map<Month, Integer> monthlyAttendance,
                                     Map<EventCategory, Integer> savedEventsByCategory) { }
    public record OrganizerStatistics(int totalEvents, int publishedEvents, int ticketsSold,
                                      BigDecimal totalRevenue, Map<Month, Integer> monthlyEventsCreated,
                                      Map<EventCategory, Integer> eventsByCategory) { }
    public record OrganizerEventSummary(UUID eventId, String title, LocalDateTime eventDate, String venueName,
                                        EventStatus status, EventCategory category, int capacity,
                                        int ticketsSold, BigDecimal revenue) { }
    public record JsonSystemStatistics(int totalUsers, int totalAttendees, int totalOrganizers, int totalEvents,
                                       int registeredVenues, int totalBookings, Map<Role, Integer> usersByRole,
                                       Map<EventStatus, Integer> eventsByStatus) { }
}
