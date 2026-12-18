package entrada.service;

import com.google.gson.JsonObject;
import entrada.database.JsonStorage;
import entrada.enums.BookingStatus;
import entrada.enums.EventCategory;
import entrada.enums.PaymentMethod;
import entrada.model.event.Event;
import entrada.model.event.TicketTier;
import entrada.model.event.Venue;
import entrada.model.user.Attendee;
import entrada.model.user.EventOrganizer;
import entrada.repository.EventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CheckoutTest {
    private final Attendee attendee = new Attendee("Alex", "a@example.org", "secret");
    private final TicketTier paid = new TicketTier("Regular", new BigDecimal("15.75"), 3);
    private final TicketTier free = new TicketTier("Guest", BigDecimal.ZERO, 1);
    private final Instant now = Instant.now();
    private Event event;
    private Path file;
    private CheckoutService checkout;

    @BeforeEach
    void setup(@TempDir Path directory) {
        file = directory.resolve("events.json");
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        event = new EventService(new EventRepository(file)).publish(
                new EventOrganizer("Sam", "s@example.org", "hash", "Events Co"),
                "Show", "Description", EventCategory.THEATER, new Venue("Hall", "Cairo", 4),
                start, start.plusHours(1), List.of(paid, free));
        checkout = service(now);
    }

    private CheckoutService service(Instant time) {
        return new CheckoutService(new EventRepository(file), Clock.fixed(time, ZoneId.systemDefault()));
    }

    private Instant reserve(int quantity) {
        return checkout.reserve(attendee, event.getId(), paid.getId(), quantity, paid.getPrice());
    }

    private int stock() {
        return new EventRepository(file).findById(event.getId()).getTicketTiers().getFirst().getAvailableQuantity();
    }

    private JsonObject order() throws Exception {
        return new JsonStorage(file).read().get(0).getAsJsonObject().getAsJsonArray("bookings").get(0).getAsJsonObject();
    }

    @Test
    void paidBookingPersistsWithExactTotalAndNoSecondDeduction() throws Exception {
        reserve(2);
        assertEquals(1, stock());
        var booking = checkout.confirm(attendee, PaymentMethod.WALLET, false);
        assertEquals(new BigDecimal("31.50"), booking.getTotalAmount());
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        assertEquals(1, stock());
        assertEquals(event.getId(), booking.getEvent().getId());
        assertEquals(paid.getId().toString(), order().get("tierId").getAsString());
        assertEquals(attendee.getId().toString(), order().get("attendeeId").getAsString());
        assertEquals("CONFIRMED", order().get("status").getAsString());
        assertEquals("COMPLETED", order().getAsJsonObject("payment").get("status").getAsString());
        assertEquals(2, order().getAsJsonArray("tickets").size());
        assertEquals(booking.getTickets().getFirst().getId().toString(),
                order().getAsJsonArray("tickets").get(0).getAsJsonObject().get("id").getAsString());
        assertFalse(Files.readString(file).contains("secret"));
    }

    @Test
    void failedPaymentReleasesTickets() throws Exception {
        reserve(3);
        assertThrows(IllegalStateException.class, () -> checkout.confirm(attendee, PaymentMethod.CARD, true));
        assertEquals(3, stock());
        assertEquals("FAILED", order().getAsJsonObject("payment").get("status").getAsString());
        assertEquals("CANCELLED", order().get("status").getAsString());
    }

    @Test
    void freeCheckoutNeedsNoPayment() throws Exception {
        checkout.reserve(attendee, event.getId(), free.getId(), 1, BigDecimal.ZERO);
        assertEquals(BookingStatus.CONFIRMED, checkout.confirm(attendee, null, false).getStatus());
        assertFalse(order().has("payment"));
        assertEquals(3, stock());
    }

    @Test
    void rejectsInvalidQuantityAndOverselling() {
        assertThrows(IllegalArgumentException.class, () -> reserve(0));
        assertThrows(IllegalStateException.class, () -> reserve(4));
        reserve(3);
        Attendee other = new Attendee("Sue", "sue@example.org", "hash");
        assertThrows(IllegalStateException.class, () -> service(now).reserve(other, event.getId(),
                paid.getId(), 1, paid.getPrice()));
        assertEquals(0, stock());
    }

    @Test
    void cancellationReleasesOnce() {
        reserve(1);
        assertThrows(IllegalStateException.class, () -> reserve(1));
        assertThrows(IllegalStateException.class, () -> service(now).reserve(attendee, event.getId(),
                paid.getId(), 1, paid.getPrice()));
        checkout.cancel(attendee);
        assertThrows(IllegalStateException.class, () -> checkout.cancel(attendee));
        assertEquals(3, stock());
    }

    @Test
    void restartedApplicationReleasesExpiredReservationsOnce() throws Exception {
        assertEquals(now.plusSeconds(600), reserve(2));
        service(now.plusSeconds(599)).releaseExpired();
        assertEquals(1, stock());
        service(now.plusSeconds(600)).releaseExpired();
        service(now.plusSeconds(601)).releaseExpired();
        assertEquals(3, stock());
        assertEquals("EXPIRED", order().get("status").getAsString());
        assertThrows(IllegalStateException.class, () -> checkout.confirm(attendee, PaymentMethod.CARD, false));
    }

    @Test
    void duplicateConfirmationRejected() {
        reserve(2);
        checkout.confirm(attendee, PaymentMethod.CARD, false);
        assertThrows(IllegalStateException.class, () -> checkout.confirm(attendee, PaymentMethod.CARD, false));
        assertEquals(1, stock());
    }

    @Test
    void failedSaveLeavesReservationRetryable() throws Exception {
        reserve(2);
        Path lock = file.resolveSibling("events.lock");
        Files.delete(lock);
        Files.createDirectory(lock);
        assertThrows(IllegalStateException.class, () -> checkout.confirm(attendee, PaymentMethod.CARD, false));
        assertTrue(checkout.isPending());
        assertEquals("PENDING", order().get("status").getAsString());
        Files.delete(lock);
        checkout.cancel(attendee);
        assertEquals(3, stock());
    }
}
