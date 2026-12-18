package entrada.repository;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.google.gson.reflect.TypeToken;
import entrada.enums.EventCategory;
import entrada.enums.EventStatus;

import java.io.IOException;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class EventRepository implements IEventRepository {

    private static final Path EVENTS_FILE = Path.of("src/main/resources/data/events.json");
    private static final Path SAVED_EVENTS_FILE = Path.of("src/main/resources/data/saved_events.json");

    private final Gson gson = new GsonBuilder()
            .setPrettyPrinting()
            .registerTypeAdapter(LocalDateTime.class, new LocalDateTimeAdapter())
            .create();

    @Override
    public List<EventData> findPublishedEvents() {
        List<EventData> published = new ArrayList<>();
        for (EventJson record : readList(EVENTS_FILE, EventJson.class)) {
            if (record.status == EventStatus.PUBLISHED) {
                published.add(toEventData(record));
            }
        }
        return published;
    }

    @Override
    public EventData findById(UUID eventId) {
        if (eventId == null) {
            return null;
        }
        for (EventJson record : readList(EVENTS_FILE, EventJson.class)) {
            if (eventId.equals(record.id)) {
                return toEventData(record);
            }
        }
        return null;
    }

    @Override
    public boolean isEventSaved(UUID attendeeId, UUID eventId) {
        return readList(SAVED_EVENTS_FILE, SavedEntry.class).stream()
                .anyMatch(entry -> matches(entry, attendeeId, eventId));
    }

    @Override
    public void saveEvent(UUID attendeeId, UUID eventId) {
        if (attendeeId == null || eventId == null) {
            return;
        }
        List<SavedEntry> entries = readList(SAVED_EVENTS_FILE, SavedEntry.class);
        if (entries.stream().noneMatch(entry -> matches(entry, attendeeId, eventId))) {
            entries.add(new SavedEntry(attendeeId, eventId));
            writeSavedEntries(entries);
        }
    }

    @Override
    public void removeSavedEvent(UUID attendeeId, UUID eventId) {
        List<SavedEntry> entries = readList(SAVED_EVENTS_FILE, SavedEntry.class);
        entries.removeIf(entry -> matches(entry, attendeeId, eventId));
        writeSavedEntries(entries);
    }

    private boolean matches(SavedEntry entry, UUID attendeeId, UUID eventId) {
        return Objects.equals(entry.attendeeId, attendeeId)
                && Objects.equals(entry.eventId, eventId);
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

    private void writeSavedEntries(List<SavedEntry> entries) {
        try {
            Files.createDirectories(SAVED_EVENTS_FILE.getParent());
            Files.writeString(SAVED_EVENTS_FILE, gson.toJson(entries));
        } catch (IOException e) {
            throw new IllegalStateException("Failed to write saved_events.json", e);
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
            if (isFree()) {
                return "Free";
            }

            int totalSeats = 0;
            int availableSeats = 0;
            for (TierData tier : ticketTiers) {
                totalSeats += tier.getTotalQuantity();
                availableSeats += tier.getAvailableQuantity();
            }

            if (availableSeats == 0) {
                return "Sold Out";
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
