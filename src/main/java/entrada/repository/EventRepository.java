package entrada.repository;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.google.gson.reflect.TypeToken;
import entrada.database.JsonStorage;
import entrada.enums.BookingStatus;
import entrada.enums.EventCategory;
import entrada.enums.EventStatus;
import entrada.enums.PaymentStatus;
import entrada.model.booking.Booking;
import entrada.model.booking.Payment;
import entrada.model.booking.Ticket;
import entrada.model.event.Event;
import entrada.model.event.TicketTier;
import entrada.model.event.Venue;

import java.io.IOException;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.function.Consumer;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import static java.nio.file.StandardOpenOption.CREATE;
import static java.nio.file.StandardOpenOption.WRITE;

public class EventRepository implements IEventRepository {

    private static final Path EVENTS_FILE = Path.of("src/main/resources/data/events.json");
    private static final Path SAVED_EVENTS_FILE = Path.of("src/main/resources/data/saved_events.json");

    private final Path eventsFile;
    private final Path savedEventsFile;
    private final Path lockFile;
    private final Path savedLockFile;
    private final JsonStorage storage;

    public EventRepository() {
        this(EVENTS_FILE, SAVED_EVENTS_FILE, Path.of("data", "events.lock"),
                Path.of("data", "saved_events.lock"));
    }

    public EventRepository(Path file) {
        this(file, file.resolveSibling("saved_events.json"), file.resolveSibling("events.lock"),
                file.resolveSibling("saved_events.lock"));
    }

    private EventRepository(Path file, Path savedEventsFile, Path lockFile, Path savedLockFile) {
        this.eventsFile = file;
        this.savedEventsFile = savedEventsFile;
        this.lockFile = lockFile;
        this.savedLockFile = savedLockFile;
        this.storage = new JsonStorage(file);
    }

    // Keep inventory and its bookings in the same atomic file replacement.
    private void update(Consumer<JsonArray> change) {
        synchronized (EventRepository.class) {
            try {
                Files.createDirectories(lockFile.toAbsolutePath().getParent());
                try (FileChannel channel = FileChannel.open(lockFile, CREATE, WRITE);
                     FileLock lock = channel.lock()) {
                    JsonArray rows = storage.read();
                    JsonArray original = rows.deepCopy();
                    change.accept(rows);
                    if (!rows.equals(original)) storage.write(rows);
                }
            } catch (IOException e) {
                throw new IllegalStateException("Could not save event data. Please retry.", e);
            }
        }
    }

    @Override
    public void insert(Event event) {
        update(rows -> insert(rows, event));
    }

    private void insert(JsonArray rows, Event event) {
        Venue venue = event.getVenue();
        for (JsonElement element : rows) {
            EventData other = toEventData(gson.fromJson(element, EventJson.class));
            if (other.getStatus() == EventStatus.CANCELLED) continue;
            if (venue.getName().equalsIgnoreCase(other.getVenueName().trim())
                    && venue.getAddress().equalsIgnoreCase(other.getVenueAddress().trim())
                    && event.getStartDateTime().isBefore(other.getEndDateTime())
                    && event.getEndDateTime().isAfter(other.getStartDateTime())) {
                throw new IllegalArgumentException("This venue is already booked at that time.");
            }
        }
        JsonObject row = new JsonObject();
        row.addProperty("id", event.getId().toString());
        row.addProperty("title", event.getTitle());
        row.addProperty("description", event.getDescription());
        row.addProperty("category", event.getCategory().name());
        row.addProperty("startDateTime", event.getStartDateTime().toString());
        row.addProperty("endDateTime", event.getEndDateTime().toString());
        row.addProperty("organizerId", event.getOrganizer().getId().toString());
        row.addProperty("organizerName", event.getOrganizer().getOrganizationName());
        row.addProperty("status", event.getStatus().name());
        row.addProperty("createdAt", event.getCreatedAt().toString());
        row.add("venue", gson.toJsonTree(venue));
        row.add("ticketTiers", gson.toJsonTree(event.getTicketTiers()));
        rows.add(row);
    }

    private JsonObject findRow(JsonArray rows, UUID id) {
        for (JsonElement element : rows) {
            JsonObject row = element.getAsJsonObject();
            if (row.get("id").getAsString().equals(id.toString())) return row;
        }
        throw new IllegalStateException("The selected record is no longer available.");
    }

    public Event loadForBooking(UUID eventId) {
        try {
            // Only event and tier fields are needed here. Organizer accounts stay in users.json.
            return gson.fromJson(findRow(storage.read(), eventId), Event.class);
        } catch (IOException e) {
            throw new IllegalStateException("Could not read event data.", e);
        }
    }

    private JsonArray bookings(JsonObject event) {
        if (!event.has("bookings")) event.add("bookings", new JsonArray());
        return event.getAsJsonArray("bookings");
    }

    public void reserve(Booking booking, TicketTier tier, Instant deadline) {
        update(rows -> reserve(rows, booking, tier, deadline));
    }

    private void reserve(JsonArray rows, Booking booking, TicketTier tier, Instant deadline) {
        JsonObject event = findRow(rows, booking.getEvent().getId());
        JsonObject stock = findRow(event.getAsJsonArray("ticketTiers"), tier.getId());
        JsonArray orders = bookings(event);
        for (JsonElement element : orders) {
            JsonObject order = element.getAsJsonObject();
            if (pending(order) && order.get("attendeeId").getAsString().equals(booking.getAttendee().getId().toString())
                    && order.get("tierId").getAsString().equals(tier.getId().toString())) {
                throw new IllegalStateException("You already have a reservation for this tier.");
            }
        }
        if (!"PUBLISHED".equals(event.get("status").getAsString())
                || stock.get("price").getAsBigDecimal().compareTo(tier.getPrice()) != 0
                || stock.get("availableQuantity").getAsInt() != tier.getAvailableQuantity() + booking.getTickets().size()) {
            throw new IllegalStateException("Availability changed. Reopen the event and try again.");
        }
        stock.addProperty("availableQuantity", tier.getAvailableQuantity());
        JsonObject order = new JsonObject();
        order.addProperty("id", booking.getId().toString());
        order.addProperty("attendeeId", booking.getAttendee().getId().toString());
        order.addProperty("tierId", tier.getId().toString());
        order.addProperty("createdAt", booking.getCreatedAt().toString());
        order.addProperty("expiresAt", deadline.toString());
        order.addProperty("total", booking.getTotalAmount());
        order.addProperty("status", booking.getStatus().name());
        JsonArray tickets = new JsonArray();
        for (Ticket ticket : booking.getTickets()) {
            JsonObject item = new JsonObject();
            item.addProperty("id", ticket.getId().toString());
            item.addProperty("issuedAt", ticket.getIssuedAt().toString());
            item.addProperty("status", ticket.getStatus().name());
            tickets.add(item);
        }
        order.add("tickets", tickets);
        orders.add(order);
    }

    private boolean pending(JsonObject order) {
        return "PENDING".equals(order.get("status").getAsString());
    }

    private void release(JsonObject event, JsonObject order, BookingStatus status) {
        UUID tierId = UUID.fromString(order.get("tierId").getAsString());
        JsonObject stock = findRow(event.getAsJsonArray("ticketTiers"), tierId);
        TicketTier tier = gson.fromJson(stock, TicketTier.class);
        tier.release(order.getAsJsonArray("tickets").size());
        stock.addProperty("availableQuantity", tier.getAvailableQuantity());
        order.addProperty("status", status.name());
        for (JsonElement ticket : order.getAsJsonArray("tickets")) {
            ticket.getAsJsonObject().addProperty("status", "CANCELLED");
        }
    }

    public void expireReservations(Instant now) {
        update(rows -> expireReservations(rows, now));
    }

    private void expireReservations(JsonArray rows, Instant now) {
        for (JsonElement element : rows) {
            JsonObject event = element.getAsJsonObject();
            if (!event.has("bookings")) continue;
            for (JsonElement item : bookings(event)) {
                JsonObject order = item.getAsJsonObject();
                if (pending(order) && !now.isBefore(Instant.parse(order.get("expiresAt").getAsString()))) {
                    release(event, order, BookingStatus.EXPIRED);
                }
            }
        }
    }

    public void finish(Booking booking, BookingStatus status, Payment payment, Instant now) {
        update(rows -> finish(rows, booking, status, payment, now));
    }

    private void finish(JsonArray rows, Booking booking, BookingStatus status, Payment payment, Instant now) {
        JsonObject event = findRow(rows, booking.getEvent().getId());
        JsonObject order = findRow(bookings(event), booking.getId());
        if (!pending(order)) throw new IllegalStateException("Reservation already closed.");
        if (status == BookingStatus.CONFIRMED) {
            if (order.get("total").getAsBigDecimal().signum() > 0
                    && (payment == null || payment.getStatus() != PaymentStatus.COMPLETED
                    || payment.getAmount().compareTo(order.get("total").getAsBigDecimal()) != 0)) {
                throw new IllegalStateException("Payment has not completed.");
            }
            if (!"PUBLISHED".equals(event.get("status").getAsString())
                    || !now.isBefore(Instant.parse(order.get("expiresAt").getAsString()))) {
                throw new IllegalStateException("This reservation is no longer valid.");
            }
            order.addProperty("status", "CONFIRMED");
        } else {
            release(event, order, status);
        }
        if (payment != null) {
            JsonObject receipt = new JsonObject();
            receipt.addProperty("id", payment.getId().toString());
            receipt.addProperty("amount", payment.getAmount());
            receipt.addProperty("method", payment.getPaymentMethod().name());
            receipt.addProperty("status", payment.getStatus().name());
            receipt.addProperty("createdAt", payment.getCreatedAt().toString());
            if (payment.getCompletedAt() != null) {
                receipt.addProperty("completedAt", payment.getCompletedAt().toString());
            }
            order.add("payment", receipt);
        }
    }

    private final Gson gson = new GsonBuilder()
            .setPrettyPrinting()
            .registerTypeAdapter(LocalDateTime.class, new LocalDateTimeAdapter())
            .create();

    @Override
    public List<EventData> findPublishedEvents() {
        expireReservations(Instant.now());
        List<EventData> published = new ArrayList<>();
        for (EventJson record : readList(eventsFile, EventJson.class)) {
            if (record.status == EventStatus.PUBLISHED) {
                published.add(toEventData(record));
            }
        }
        return published;
    }

    @Override
    public EventData findById(UUID eventId) {
        expireReservations(Instant.now());
        if (eventId == null) {
            return null;
        }
        for (EventJson record : readList(eventsFile, EventJson.class)) {
            if (eventId.equals(record.id)) {
                return toEventData(record);
            }
        }
        return null;
    }

    @Override
    public List<EventData> findEventsByOrganizer(UUID organizerId) {
        expireReservations(Instant.now());
        if (organizerId == null) {
            return List.of();
        }
        List<EventData> owned = new ArrayList<>();
        for (EventJson record : readList(eventsFile, EventJson.class)) {
            if (organizerId.equals(record.organizerId)) {
                owned.add(toEventData(record));
            }
        }
        owned.sort((first, second) -> compareDates(first.getStartDateTime(), second.getStartDateTime()));
        return owned;
    }

    private int compareDates(LocalDateTime first, LocalDateTime second) {
        if (first == null) return second == null ? 0 : 1;
        if (second == null) return -1;
        return first.compareTo(second);
    }

    @Override
    public void updateEvent(EventData updated) {
        if (updated == null || updated.getId() == null || updated.getOrganizerId() == null) {
            throw new IllegalArgumentException("Event details are required.");
        }
        update(rows -> {
            JsonObject row = findRow(rows, updated.getId());
            requireOwner(row, updated.getOrganizerId(), "You can only edit your own events.");
            validateVenueAvailability(rows, updated);
            applyEventUpdate(row, updated);
        });
    }

    private void requireOwner(JsonObject row, UUID organizerId, String message) {
        if (!organizerId.toString().equals(row.get("organizerId").getAsString())) {
            throw new IllegalArgumentException(message);
        }
    }

    private void validateVenueAvailability(JsonArray rows, EventData updated) {
        String venueName = valueOrEmpty(updated.getVenueName()).trim();
        String venueAddress = valueOrEmpty(updated.getVenueAddress()).trim();
        for (JsonElement element : rows) {
            EventData other = toEventData(gson.fromJson(element, EventJson.class));
            if (updated.getId().equals(other.getId()) || other.getStatus() == EventStatus.CANCELLED) {
                continue;
            }
            if (sameVenue(venueName, venueAddress, other) && overlaps(updated, other)) {
                throw new IllegalArgumentException("This venue is already booked at that time.");
            }
        }
    }

    private boolean sameVenue(String venueName, String venueAddress, EventData other) {
        return venueName.equalsIgnoreCase(valueOrEmpty(other.getVenueName()).trim())
                && venueAddress.equalsIgnoreCase(valueOrEmpty(other.getVenueAddress()).trim());
    }

    private boolean overlaps(EventData first, EventData second) {
        return first.getStartDateTime().isBefore(second.getEndDateTime())
                && first.getEndDateTime().isAfter(second.getStartDateTime());
    }

    private void applyEventUpdate(JsonObject row, EventData updated) {
        row.addProperty("title", updated.getTitle());
        row.addProperty("description", updated.getDescription());
        row.addProperty("category", updated.getCategory().name());
        row.addProperty("startDateTime", updated.getStartDateTime().toString());
        row.addProperty("endDateTime", updated.getEndDateTime().toString());
        row.add("venue", venueJson(row, updated));
        row.add("ticketTiers", ticketTierJson(updated.getTicketTiers()));
    }

    private JsonObject venueJson(JsonObject row, EventData updated) {
        JsonObject venue = new JsonObject();
        String venueId = row.has("venue") && row.get("venue").isJsonObject()
                && row.getAsJsonObject("venue").has("id")
                ? row.getAsJsonObject("venue").get("id").getAsString()
                : UUID.randomUUID().toString();
        venue.addProperty("id", venueId);
        venue.addProperty("name", valueOrEmpty(updated.getVenueName()).trim());
        venue.addProperty("address", valueOrEmpty(updated.getVenueAddress()).trim());
        venue.addProperty("capacity", updated.getCapacity());
        return venue;
    }

    private JsonArray ticketTierJson(List<TierData> tiers) {
        JsonArray rows = new JsonArray();
        for (TierData tier : tiers) {
            JsonObject item = new JsonObject();
            item.addProperty("id", tier.getId().toString());
            item.addProperty("name", tier.getName());
            item.addProperty("price", tier.getPrice());
            item.addProperty("totalQuantity", tier.getTotalQuantity());
            item.addProperty("availableQuantity", tier.getAvailableQuantity());
            rows.add(item);
        }
        return rows;
    }

    @Override
    public void checkInTicket(UUID organizerId, UUID eventId, UUID ticketId) {
        if (organizerId == null || eventId == null || ticketId == null) {
            throw new IllegalArgumentException("Select an event and enter a ticket ID.");
        }
        update(rows -> {
            JsonObject event = findRow(rows, eventId);
            requireOwner(event, organizerId, "You can only check in tickets for your own events.");
            JsonObject ticket = findTicket(event, ticketId);
            if (!"VALID".equals(ticket.get("status").getAsString())) {
                throw new IllegalArgumentException("This ticket is not valid for check-in.");
            }
            ticket.addProperty("status", "USED");
        });
    }

    private JsonObject findTicket(JsonObject event, UUID ticketId) {
        if (event.has("bookings")) {
            for (JsonElement bookingElement : event.getAsJsonArray("bookings")) {
                JsonObject booking = bookingElement.getAsJsonObject();
                if (!isConfirmedBookingWithTickets(booking)) {
                    continue;
                }
                for (JsonElement ticketElement : booking.getAsJsonArray("tickets")) {
                    JsonObject ticket = ticketElement.getAsJsonObject();
                    if (ticketId.toString().equals(ticket.get("id").getAsString())) {
                        return ticket;
                    }
                }
            }
        }
        throw new IllegalArgumentException("Ticket not found for this event.");
    }

    private boolean isConfirmedBookingWithTickets(JsonObject booking) {
        return "CONFIRMED".equals(booking.get("status").getAsString()) && booking.has("tickets");
    }

    @Override
    public boolean isEventSaved(UUID attendeeId, UUID eventId) {
        if (attendeeId == null || eventId == null) {
            return false;
        }
        synchronized (EventRepository.class) {
            return readSavedEntries().stream().anyMatch(entry -> matches(entry, attendeeId, eventId));
        }
    }

    @Override
    public void saveEvent(UUID attendeeId, UUID eventId) {
        if (attendeeId == null || eventId == null) {
            return;
        }
        updateSaved(entries -> {
            if (entries.stream().noneMatch(entry -> matches(entry, attendeeId, eventId))) {
                entries.add(new SavedEntry(attendeeId, eventId));
            }
        });
    }

    @Override
    public void removeSavedEvent(UUID attendeeId, UUID eventId) {
        if (attendeeId == null || eventId == null) {
            return;
        }
        updateSaved(entries -> entries.removeIf(entry -> matches(entry, attendeeId, eventId)));
    }

    @Override
    public List<UUID> findSavedEventIds(UUID attendeeId) {
        if (attendeeId == null) {
            return List.of();
        }
        synchronized (EventRepository.class) {
            List<UUID> ids = new ArrayList<>();
            for (SavedEntry entry : readSavedEntries()) {
                if (attendeeId.equals(entry.attendeeId) && entry.eventId != null && !ids.contains(entry.eventId)) {
                    ids.add(entry.eventId);
                }
            }
            return ids;
        }
    }

    @Override
    public void reorderSavedEvents(UUID attendeeId, List<UUID> eventIds) {
        if (attendeeId == null || eventIds == null) {
            return;
        }
        updateSaved(entries -> {
            List<SavedEntry> reordered = new ArrayList<>();
            for (SavedEntry entry : entries) {
                if (!attendeeId.equals(entry.attendeeId)) {
                    reordered.add(entry);
                }
            }
            for (UUID eventId : eventIds) {
                if (eventId == null) {
                    continue;
                }
                boolean existed = entries.stream().anyMatch(entry -> matches(entry, attendeeId, eventId));
                boolean added = reordered.stream().anyMatch(entry -> matches(entry, attendeeId, eventId));
                if (existed && !added) {
                    reordered.add(new SavedEntry(attendeeId, eventId));
                }
            }
            entries.clear();
            entries.addAll(reordered);
        });
    }

    private boolean matches(SavedEntry entry, UUID attendeeId, UUID eventId) {
        return Objects.equals(entry.attendeeId, attendeeId)
                && Objects.equals(entry.eventId, eventId);
    }

    private void updateSaved(Consumer<List<SavedEntry>> change) {
        synchronized (EventRepository.class) {
            try {
                Files.createDirectories(savedLockFile.toAbsolutePath().getParent());
                try (FileChannel channel = FileChannel.open(savedLockFile, CREATE, WRITE);
                     FileLock lock = channel.lock()) {
                    List<SavedEntry> entries = readSavedEntries();
                    String before = gson.toJson(entries);
                    change.accept(entries);
                    if (!before.equals(gson.toJson(entries))) {
                        writeSavedEntries(entries);
                    }
                }
            } catch (IOException e) {
                throw new IllegalStateException("Could not save saved events. Please retry.", e);
            }
        }
    }

    private List<SavedEntry> readSavedEntries() {
        try {
            if (Files.notExists(savedEventsFile)) {
                return new ArrayList<>();
            }
            String json = Files.readString(savedEventsFile);
            if (json.isBlank()) {
                return new ArrayList<>();
            }
            Type listType = TypeToken.getParameterized(List.class, SavedEntry.class).getType();
            List<SavedEntry> entries = gson.fromJson(json, listType);
            return entries != null ? new ArrayList<>(entries) : new ArrayList<>();
        } catch (IOException | JsonParseException e) {
            throw new IllegalStateException("Could not read saved events.", e);
        }
    }

    private void writeSavedEntries(List<SavedEntry> entries) {
        Path target = savedEventsFile.toAbsolutePath();
        try {
            Files.createDirectories(target.getParent());
            Path temp = Files.createTempFile(target.getParent(), "entrada-saved-", ".tmp");
            try {
                Files.writeString(temp, gson.toJson(entries));
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to write saved_events.json", e);
        }
    }

    private EventData toEventData(EventJson record) {
        VenueJson venue = record.venue;
        String venueName = venue != null && venue.name != null ? venue.name : "";
        String venueAddress = venue != null && venue.address != null ? venue.address : "";
        int capacity = venue != null ? venue.capacity : 0;

        List<TierData> tiers = new ArrayList<>();
        if (record.ticketTiers != null) {
            for (TierJson tier : record.ticketTiers) {
                tiers.add(toTierData(tier));
            }
        }

        return new EventData(
                record.id,
                valueOrEmpty(record.title),
                valueOrEmpty(record.description),
                record.category,
                record.startDateTime,
                record.endDateTime,
                record.organizerId,
                valueOrEmpty(record.organizerName),
                venueName,
                venueAddress,
                capacity,
                record.status,
                record.createdAt,
                tiers
        );
    }

    private TierData toTierData(TierJson tier) {
        if (tier == null) {
            return new TierData(null, "", BigDecimal.ZERO, 0, 0);
        }
        return new TierData(
                tier.id,
                valueOrEmpty(tier.name),
                tier.price != null ? tier.price : BigDecimal.ZERO,
                tier.totalQuantity,
                tier.availableQuantity
        );
    }

    private String valueOrEmpty(String value) {
        return value != null ? value : "";
    }

    private <T> List<T> readList(Path file, Class<T> elementType) {
        if (!Files.exists(file)) {
            return new ArrayList<>();
        }
        try {
            String json = Files.readString(file);
            if (json.isBlank()) {
                return new ArrayList<>();
            }
            Type listType = TypeToken.getParameterized(List.class, elementType).getType();
            List<T> values = gson.fromJson(json, listType);
            return values != null ? values : new ArrayList<>();
        } catch (IOException | JsonParseException e) {
            return new ArrayList<>();
        }
    }

    private static final class LocalDateTimeAdapter
            implements JsonSerializer<LocalDateTime>, JsonDeserializer<LocalDateTime> {

        @Override
        public JsonElement serialize(LocalDateTime src, Type type, JsonSerializationContext context) {
            return new JsonPrimitive(src.toString());
        }

        @Override
        public LocalDateTime deserialize(JsonElement json, Type type, JsonDeserializationContext context) {
            return LocalDateTime.parse(json.getAsString());
        }
    }

    // Public classes used by EventService, EventController, and Views
    public static class EventData {
        private final UUID id;
        private final String title;
        private final String description;
        private final EventCategory category;
        private final LocalDateTime startDateTime;
        private final LocalDateTime endDateTime;
        private final UUID organizerId;
        private final String organizerName;
        private final String venueName;
        private final String venueAddress;
        private final int capacity;
        private final EventStatus status;
        private final LocalDateTime createdAt;
        private final List<TierData> ticketTiers;

        public EventData(UUID id, String title, String description, EventCategory category,
                         LocalDateTime startDateTime, LocalDateTime endDateTime,
                         UUID organizerId, String organizerName,
                         String venueName, String venueAddress, int capacity,
                         EventStatus status, LocalDateTime createdAt,
                         List<TierData> ticketTiers) {
            this.id = id;
            this.title = title;
            this.description = description;
            this.category = category;
            this.startDateTime = startDateTime;
            this.endDateTime = endDateTime;
            this.organizerId = organizerId;
            this.organizerName = organizerName;
            this.venueName = venueName;
            this.venueAddress = venueAddress;
            this.capacity = capacity;
            this.status = status;
            this.createdAt = createdAt;
            this.ticketTiers = ticketTiers == null ? List.of() : List.copyOf(ticketTiers);
        }

        public UUID getId() {
            return id;
        }

        public String getTitle() {
            return title;
        }

        public String getDescription() {
            return description;
        }

        public EventCategory getCategory() {
            return category;
        }

        public LocalDateTime getStartDateTime() {
            return startDateTime;
        }

        public LocalDateTime getEndDateTime() {
            return endDateTime;
        }

        public UUID getOrganizerId() {
            return organizerId;
        }

        public String getOrganizerName() {
            return organizerName;
        }

        public String getVenueName() {
            return venueName;
        }

        public String getVenueAddress() {
            return venueAddress;
        }

        public int getCapacity() {
            return capacity;
        }

        public EventStatus getStatus() {
            return status;
        }

        public LocalDateTime getCreatedAt() {
            return createdAt;
        }

        public List<TierData> getTicketTiers() {
            return List.copyOf(ticketTiers);
        }

        public boolean isFree() {
            if (ticketTiers.isEmpty()) {
                return false;
            }
            for (TierData tier : ticketTiers) {
                if (tier.getPrice().compareTo(BigDecimal.ZERO) != 0) {
                    return false;
                }
            }
            return true;
        }

        public BigDecimal getStartingPrice() {
            BigDecimal lowest = null;
            for (TierData tier : ticketTiers) {
                if (lowest == null || tier.getPrice().compareTo(lowest) < 0) {
                    lowest = tier.getPrice();
                }
            }
            return lowest != null ? lowest : BigDecimal.ZERO;
        }

        public String getStatusBadge() {
            if (ticketTiers.isEmpty()) {
                return "No Tickets";
            }

            int totalSeats = 0;
            int availableSeats = 0;
            for (TierData tier : ticketTiers) {
                totalSeats += tier.getTotalQuantity();
                availableSeats += tier.getAvailableQuantity();
            }

            if (availableSeats <= 0) {
                return "Sold Out";
            }
            if (isFree()) {
                return "Free";
            }
            if (totalSeats > 0 && (double) availableSeats / totalSeats <= 0.25) {
                return "Selling Fast";
            }
            return "Available";
        }
    }

    public static class TierData {
        private final UUID id;
        private final String name;
        private final BigDecimal price;
        private final int totalQuantity;
        private final int availableQuantity;

        public TierData(UUID id, String name, BigDecimal price, int totalQuantity, int availableQuantity) {
            this.id = id;
            this.name = name;
            this.price = price;
            this.totalQuantity = totalQuantity;
            this.availableQuantity = availableQuantity;
        }

        public UUID getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        public BigDecimal getPrice() {
            return price;
        }

        public int getTotalQuantity() {
            return totalQuantity;
        }

        public int getAvailableQuantity() {
            return availableQuantity;
        }
    }

    // Internal classes matching the nested JSON structure in events.json & saved_events.json
    private static class EventJson {
        UUID id;
        String title;
        String description;
        EventCategory category;
        LocalDateTime startDateTime;
        LocalDateTime endDateTime;
        UUID organizerId;
        String organizerName;
        EventStatus status;
        LocalDateTime createdAt;
        VenueJson venue;
        List<TierJson> ticketTiers;
    }

    private static class VenueJson {
        UUID id;
        String name;
        String address;
        int capacity;
    }

    private static class TierJson {
        UUID id;
        String name;
        BigDecimal price;
        int totalQuantity;
        int availableQuantity;
    }

    private static class SavedEntry {
        UUID attendeeId;
        UUID eventId;

        SavedEntry() {
        }

        SavedEntry(UUID attendeeId, UUID eventId) {
            this.attendeeId = attendeeId;
            this.eventId = eventId;
        }
    }
}
