package entrada.service;

import entrada.enums.EventCategory;
import entrada.enums.EventStatus;
import entrada.model.event.Event;
import entrada.repository.EventRepository.EventData;
import entrada.repository.EventRepository.TierData;
import entrada.repository.EventRepository;
import entrada.repository.IEventRepository;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EventServiceTest {

    private static final UUID WORKSHOP_ID = UUID.fromString("33333333-3333-3333-3333-333333333331");
    private static final UUID JAZZ_ID = UUID.fromString("33333333-3333-3333-3333-333333333332");
    private static final UUID RUN_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID ATTENDEE_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    private static final EventData WORKSHOP = event(
            WORKSHOP_ID, "Java OOP & JavaFX Workshop", EventCategory.WORKSHOP,
            "Zewail City Hall A", "6th of October, Giza", "Hands-on MVC session",
            LocalDateTime.of(2026, 12, 22, 10, 0),
            tier("44444444-4444-4444-4444-444444444441", "General Admission", "0.00", 100, 65));

    private static final EventData JAZZ = event(
            JAZZ_ID, "Cairo Jazz Night", EventCategory.CONCERT,
            "Cairo Opera House", "Zamalek, Cairo", "Live jazz performances",
            LocalDateTime.of(2026, 12, 28, 20, 0),
            tier("44444444-4444-4444-4444-444444444442", "Regular", "250.00", 60, 15),
            tier("44444444-4444-4444-4444-444444444443", "VIP", "500.00", 40, 5));

    private static final EventData RUN = event(
            RUN_ID, "Cairo 10K Night Run", EventCategory.SPORTS,
            "Heliopolis Track", "Heliopolis, Cairo", "Community night run",
            LocalDateTime.of(2027, 1, 8, 18, 0),
            tier("44444444-4444-4444-4444-444444444444", "Runner Pass", "150.00", 150, 0));

    private final StubRepository repository = new StubRepository(WORKSHOP, JAZZ, RUN);
    private final EventService service = new EventService(repository);

    @Test
    void publishedEventsAndLookupAreDelegatedToRepository() {
        assertEquals(List.of(WORKSHOP, JAZZ, RUN), service.getPublishedEvents());
        assertEquals(JAZZ, service.getEventById(JAZZ_ID));
        assertNull(service.getEventById(UUID.randomUUID()));
        assertNull(service.getEventById(null));
    }

    @Test
    void filtersByKeywordInTitleVenueAndDescription() {
        assertEquals(List.of(WORKSHOP), service.filterEvents(
                allEvents(), "javafx", null, null, null, null, null));
        assertEquals(List.of(JAZZ), service.filterEvents(
                allEvents(), "opera", null, null, null, null, null));
        assertEquals(List.of(RUN), service.filterEvents(
                allEvents(), "COMMUNITY NIGHT", null, null, null, null, null));
        assertTrue(service.filterEvents(allEvents(), "missing", null, null, null, null, null).isEmpty());
    }

    @Test
    void filtersByCategoryPriceLocationAndDateRange() {
        assertEquals(List.of(JAZZ), service.filterEvents(
                allEvents(), null, EventCategory.CONCERT, "ALL", null, null, null));

        assertEquals(List.of(WORKSHOP), service.filterEvents(
                allEvents(), null, null, "FREE", null, null, null));
        assertEquals(List.of(JAZZ, RUN), service.filterEvents(
                allEvents(), null, null, "PAID", null, null, null));

        assertEquals(List.of(JAZZ), service.filterEvents(
                allEvents(), null, null, "ALL", "zamalek", null, null));
        assertEquals(List.of(WORKSHOP), service.filterEvents(
                allEvents(), null, null, "ALL", "Giza", null, null));

        assertEquals(List.of(WORKSHOP, JAZZ), service.filterEvents(
                allEvents(), null, null, "ALL", null,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)));
        assertEquals(List.of(RUN), service.filterEvents(
                allEvents(), null, null, "ALL", null, LocalDate.of(2027, 1, 1), null));
        assertEquals(List.of(WORKSHOP, JAZZ), service.filterEvents(
                allEvents(), null, null, "ALL", null, null, LocalDate.of(2026, 12, 31)));
    }

    @Test
    void combinesFilters() {
        assertEquals(List.of(RUN), service.filterEvents(
                allEvents(), "run", EventCategory.SPORTS, "PAID", "Heliopolis",
                LocalDate.of(2027, 1, 1), LocalDate.of(2027, 2, 1)));
        assertTrue(service.filterEvents(
                allEvents(), "run", EventCategory.CONCERT, "PAID", "Heliopolis", null, null).isEmpty());
        assertEquals(3, service.filterEvents(allEvents(), null, null, null, null, null, null).size());
    }

    @Test
    void statusBadgeAndPriceCalculationsAreDelegatedToEventData() {
        assertEquals("Free", service.getStatusBadge(WORKSHOP));
        assertEquals("Selling Fast", service.getStatusBadge(JAZZ));
        assertEquals("Sold Out", service.getStatusBadge(RUN));
        assertEquals("No Tickets", service.getStatusBadge(eventWithoutTiers()));

        assertTrue(service.isFree(WORKSHOP));
        assertFalse(service.isFree(JAZZ));
        assertFalse(service.isFree(eventWithoutTiers()));

        assertEquals(0, service.getStartingPrice(WORKSHOP).compareTo(BigDecimal.ZERO));
        assertEquals(0, service.getStartingPrice(JAZZ).compareTo(new BigDecimal("250.00")));
        assertEquals(0, service.getStartingPrice(eventWithoutTiers()).compareTo(BigDecimal.ZERO));
    }

    @Test
    void ticketTiersAreDefensivelyCopied() {
        List<TierData> tiers = WORKSHOP.getTicketTiers();
        assertThrows(UnsupportedOperationException.class, () -> tiers.clear());
        assertEquals(1, WORKSHOP.getTicketTiers().size());
    }

    @Test
    void saveAndUnsaveAreOrchestratedThroughRepository() {
        assertFalse(service.isEventSaved(ATTENDEE_ID, JAZZ_ID));

        assertTrue(service.toggleSaveEvent(ATTENDEE_ID, JAZZ_ID));
        assertTrue(service.isEventSaved(ATTENDEE_ID, JAZZ_ID));
        assertTrue(repository.containsSaved(ATTENDEE_ID, JAZZ_ID));

        assertFalse(service.toggleSaveEvent(ATTENDEE_ID, JAZZ_ID));
        assertFalse(service.isEventSaved(ATTENDEE_ID, JAZZ_ID));
        assertFalse(repository.containsSaved(ATTENDEE_ID, JAZZ_ID));

        assertFalse(service.isEventSaved(UUID.randomUUID(), JAZZ_ID));
    }

    @Test
    void jsonRepositoryLoadsPublishedEventsAndMapsVenueCapacity(@TempDir Path dir)
            throws IOException {
        var file = dir.resolve("events.json");
        Files.writeString(file, """
                [
                  {"id":"33333333-3333-3333-3333-333333333331","title":"Java OOP & JavaFX Workshop",
                   "status":"PUBLISHED","venue":{"name":"Zewail City Hall A","capacity":200},
                   "ticketTiers":[{"price":0,"totalQuantity":100,"availableQuantity":65}]},
                  {"status":"PUBLISHED"}, {"status":"PUBLISHED"}, {"status":"DRAFT"}
                ]
                """);
        List<EventData> events = new EventRepository(file).findPublishedEvents();

        assertEquals(3, events.size());
        EventData first = events.get(0);
        assertEquals(WORKSHOP_ID, first.getId());
        assertEquals("Java OOP & JavaFX Workshop", first.getTitle());
        assertEquals("Zewail City Hall A", first.getVenueName());
        assertEquals(200, first.getCapacity());
        assertEquals("Free", first.getStatusBadge());
        assertEquals(0, first.getStartingPrice().compareTo(BigDecimal.ZERO));
        assertEquals(EventStatus.PUBLISHED, first.getStatus());
    }

    private static List<EventData> allEvents() {
        return List.of(WORKSHOP, JAZZ, RUN);
    }

    private static EventData eventWithoutTiers() {
        return event(UUID.randomUUID(), "Empty", EventCategory.OTHER, "Nowhere", "Nowhere",
                "", LocalDateTime.of(2026, 12, 25, 10, 0));
    }

    private static EventData event(UUID id, String title, EventCategory category,
                                   String venueName, String venueAddress, String description,
                                   LocalDateTime start, TierData... tiers) {
        return new EventData(id, title, description, category, start, start.plusHours(2),
                ATTENDEE_ID, "Cairo Events Co.", venueName, venueAddress,
                500, EventStatus.PUBLISHED, start.minusDays(1), Arrays.asList(tiers));
    }

    private static TierData tier(String id, String name, String price, int total, int available) {
        return new TierData(UUID.fromString(id), name, new BigDecimal(price), total, available);
    }

    private static final class StubRepository implements IEventRepository {
        @Override
        public void insert(Event event) {
            throw new UnsupportedOperationException();
        }
        private final List<EventData> events = new ArrayList<>();
        private final Set<SavedKey> saved = new LinkedHashSet<>();

        StubRepository(EventData... events) {
            this.events.addAll(Arrays.asList(events));
        }

        @Override
        public List<EventData> findPublishedEvents() {
            return new ArrayList<>(events);
        }

        @Override
        public EventData findById(UUID eventId) {
            if (eventId == null) {
                return null;
            }
            return events.stream()
                    .filter(event -> eventId.equals(event.getId()))
                    .findFirst()
                    .orElse(null);
        }

        @Override
        public boolean isEventSaved(UUID attendeeId, UUID eventId) {
            return containsSaved(attendeeId, eventId);
        }

        @Override
        public void saveEvent(UUID attendeeId, UUID eventId) {
            saved.add(new SavedKey(attendeeId, eventId));
        }

        @Override
        public void removeSavedEvent(UUID attendeeId, UUID eventId) {
            saved.remove(new SavedKey(attendeeId, eventId));
        }

        boolean containsSaved(UUID attendeeId, UUID eventId) {
            return saved.contains(new SavedKey(attendeeId, eventId));
        }
    }

    private record SavedKey(UUID attendeeId, UUID eventId) {
    }
}
