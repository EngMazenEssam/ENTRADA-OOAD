package entrada.service;

import entrada.enums.EventCategory;
import entrada.model.event.Event;
import entrada.model.event.TicketTier;
import entrada.model.event.Venue;
import entrada.model.user.EventOrganizer;
import entrada.repository.EventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CreateEventTest {
    @TempDir Path directory;
    private final EventOrganizer organizer = new EventOrganizer("Sam", "s@example.org", "secret", "Events Co");
    private final LocalDateTime start = LocalDateTime.now().plusDays(3);
    private final TicketTier tier = new TicketTier("Standard", BigDecimal.ZERO, 8);

    private Event publish(LocalDateTime date, String title, TicketTier... tiers) {
        EventService service = new EventService(new EventRepository(directory.resolve("events.json")));
        return service.publish(organizer, title, "Description", EventCategory.CONCERT,
                new Venue("Hall A", "Cairo", 10), date, date.plusHours(2), List.of(tiers));
    }

    @Test
    void publishedEventKeepsIdsAndExistingData() throws Exception {
        Path file = directory.resolve("events.json");
        Files.writeString(file, "[{\"status\":\"CANCELLED\",\"extra\":\"keep\"}]");
        Event event = publish(start, "Music", tier, new TicketTier("VIP", BigDecimal.TEN, 2));
        var saved = new EventRepository(file).findPublishedEvents().getFirst();
        assertEquals(event.getId(), saved.getId());
        assertEquals(organizer.getId(), saved.getOrganizerId());
        assertEquals("Events Co", saved.getOrganizerName());
        assertEquals(tier.getId(), saved.getTicketTiers().getFirst().getId());
        assertEquals(2, saved.getTicketTiers().size());
        assertTrue(Files.readString(file).contains("keep"));
        assertFalse(Files.readString(file).contains("secret"));
    }

    @Test
    void invalidDetails() {
        assertThrows(IllegalArgumentException.class, () -> publish(start, " ", tier));
        assertThrows(IllegalArgumentException.class, () -> publish(start.minusDays(5), "Show", tier));
        assertThrows(IllegalArgumentException.class, () -> publish(start, "Show"));
        assertThrows(IllegalArgumentException.class, () -> new Venue("Hall", "Cairo", 0));
    }

    @Test
    void overlappingEventsRejectedButAdjacentEventsAllowed() {
        publish(start, "Music", tier);
        assertThrows(IllegalArgumentException.class, () -> publish(start.plusMinutes(30), "Show", tier));
        publish(start.plusHours(2), "Show", new TicketTier("Free", BigDecimal.ZERO, 1));
    }

    @Test
    void validatesTiersAndCapacity() {
        assertThrows(IllegalArgumentException.class, () -> new TicketTier("A", BigDecimal.TEN, 0));
        assertThrows(IllegalArgumentException.class, () -> new TicketTier("A", BigDecimal.TEN.negate(), 1));
        assertThrows(IllegalArgumentException.class, () -> publish(start, "Show", tier,
                new TicketTier(" standard ", BigDecimal.ONE, 1)));
        assertThrows(IllegalArgumentException.class, () -> publish(start, "Show", tier,
                new TicketTier("B", BigDecimal.ONE, 3)));
    }

    @Test
    void brokenStorageIsPreserved() throws Exception {
        Path file = directory.resolve("events.json");
        Files.writeString(file, "invalid");
        assertThrows(IllegalStateException.class, () -> publish(start, "Show", tier));
        assertEquals("invalid", Files.readString(file));
    }
}
