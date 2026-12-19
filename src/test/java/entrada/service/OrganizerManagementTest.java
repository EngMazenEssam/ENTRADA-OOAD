package entrada.service;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import entrada.enums.AccountStatus;
import entrada.enums.EventCategory;
import entrada.model.event.Venue;
import entrada.model.user.EventOrganizer;
import entrada.repository.EventRepository;
import entrada.repository.EventRepository.EventData;
import entrada.repository.EventRepository.TierData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrganizerManagementTest {
    private static final UUID ORGANIZER_ID = UUID.fromString("cde0dd90-74b9-43f5-99aa-f748525eb1a2");
    private static final UUID EVENT_ID = UUID.fromString("bc2c09ed-4383-4e3a-a126-09630c8166a6");
    private static final UUID TIER_ID = UUID.fromString("6d71ceef-2a63-4e6c-ac13-f8bee4189e5e");
    private static final UUID TICKET_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Test
    void organizerCanUpdateOwnEventWithoutLosingBookingsOrTierIds(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("events.json");
        Files.writeString(file, sampleEvents());
        EventRepository repository = new EventRepository(file);
        EventService service = new EventService(repository);
        EventOrganizer organizer = organizer(ORGANIZER_ID, "Lollo");

        EventData updated = service.updateEvent(organizer, EVENT_ID, "Updated title", "Updated description",
                EventCategory.WORKSHOP, new Venue("New Hall", "New Address", 80),
                LocalDateTime.of(2030, 2, 1, 10, 0), LocalDateTime.of(2030, 2, 1, 12, 0),
                List.of(new EventService.TierUpdate(TIER_ID, "Regular", new BigDecimal("120.00"), 12)));

        assertEquals("Updated title", updated.getTitle());
        assertEquals("New Hall", updated.getVenueName());
        assertEquals(EVENT_ID, updated.getId());
        assertEquals(LocalDateTime.of(2026, 1, 1, 9, 0), updated.getCreatedAt());
        TierData tier = updated.getTicketTiers().getFirst();
        assertEquals(TIER_ID, tier.getId());
        assertEquals(new BigDecimal("120.00"), tier.getPrice());
        assertEquals(12, tier.getTotalQuantity());
        assertEquals(10, tier.getAvailableQuantity());

        JsonObject row = JsonParser.parseString(Files.readString(file)).getAsJsonArray().get(0).getAsJsonObject();
        assertEquals("CONFIRMED", row.getAsJsonArray("bookings").get(0).getAsJsonObject().get("status").getAsString());
        assertEquals("PUBLISHED", row.get("status").getAsString());
    }

    @Test
    void cannotEditAnotherOrganizersEventOrRemoveSoldTier(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("events.json");
        Files.writeString(file, sampleEvents());
        EventRepository repository = new EventRepository(file);
        EventService service = new EventService(repository);
        EventOrganizer owner = organizer(ORGANIZER_ID, "Lollo");
        EventOrganizer other = organizer(UUID.randomUUID(), "Other");

        assertThrows(IllegalArgumentException.class, () -> service.updateEvent(other, EVENT_ID,
                "Hijacked", "Description", EventCategory.WORKSHOP, new Venue("Hall", "Address", 20),
                LocalDateTime.of(2030, 2, 1, 10, 0), LocalDateTime.of(2030, 2, 1, 12, 0),
                List.of(new EventService.TierUpdate(TIER_ID, "Regular", BigDecimal.TEN, 10))));

        assertThrows(IllegalArgumentException.class, () -> service.updateEvent(owner, EVENT_ID,
                "Updated", "Description", EventCategory.WORKSHOP, new Venue("Hall", "Address", 20),
                LocalDateTime.of(2030, 2, 1, 10, 0), LocalDateTime.of(2030, 2, 1, 12, 0),
                List.of(new EventService.TierUpdate(null, "Replacement", BigDecimal.TEN, 10))));
    }

    @Test
    void organizerCanCheckInValidTicketOnlyOnce(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("events.json");
        Files.writeString(file, sampleEvents());
        EventRepository repository = new EventRepository(file);
        EventService service = new EventService(repository);
        EventOrganizer organizer = organizer(ORGANIZER_ID, "Lollo");

        service.checkInTicket(organizer, EVENT_ID, TICKET_ID);
        JsonObject row = JsonParser.parseString(Files.readString(file)).getAsJsonArray().get(0).getAsJsonObject();
        JsonObject ticket = row.getAsJsonArray("bookings").get(0).getAsJsonObject()
                .getAsJsonArray("tickets").get(0).getAsJsonObject();
        assertEquals("USED", ticket.get("status").getAsString());
        assertThrows(IllegalArgumentException.class,
                () -> service.checkInTicket(organizer, EVENT_ID, TICKET_ID));
        assertTrue(service.getEventsByOrganizer(ORGANIZER_ID).stream()
                .anyMatch(event -> EVENT_ID.equals(event.getId())));
    }

    private EventOrganizer organizer(UUID id, String organizationName) {
        return new EventOrganizer(id, "Organizer", id + "@example.com", "hash", AccountStatus.ACTIVE,
                LocalDateTime.of(2026, 1, 1, 9, 0), organizationName);
    }

    private String sampleEvents() {
        return """
                [
                  {
                    "id":"%s",
                    "title":"Original title",
                    "description":"Original description",
                    "category":"SPORTS",
                    "startDateTime":"2030-01-01T10:00:00",
                    "endDateTime":"2030-01-01T12:00:00",
                    "organizerId":"%s",
                    "organizerName":"Lollo",
                    "status":"PUBLISHED",
                    "createdAt":"2026-01-01T09:00:00",
                    "venue":{"id":"22222222-2222-2222-2222-222222222222","name":"Old Hall","address":"Old Address","capacity":50},
                    "ticketTiers":[{"id":"%s","name":"Regular","price":100,"totalQuantity":10,"availableQuantity":8}],
                    "bookings":[{
                      "id":"33333333-3333-3333-3333-333333333333",
                      "attendeeId":"44444444-4444-4444-4444-444444444444",
                      "tierId":"%s",
                      "createdAt":"2026-01-02T09:00:00",
                      "total":200,
                      "status":"CONFIRMED",
                      "tickets":[{"id":"%s","issuedAt":"2026-01-02T09:01:00","status":"VALID"}]
                    }]
                  }
                ]
                """.formatted(EVENT_ID, ORGANIZER_ID, TIER_ID, TIER_ID, TICKET_ID);
    }
}
