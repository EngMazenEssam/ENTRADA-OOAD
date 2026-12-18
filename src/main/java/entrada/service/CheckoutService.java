package entrada.service;

import entrada.enums.AccountStatus;
import entrada.enums.BookingStatus;
import entrada.enums.EventStatus;
import entrada.enums.PaymentMethod;
import entrada.model.booking.Booking;
import entrada.model.booking.Payment;
import entrada.model.event.Event;
import entrada.model.event.TicketTier;
import entrada.model.user.Attendee;
import entrada.repository.EventRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

public class CheckoutService {
    private final EventRepository repository;
    private final Clock clock;
    private Booking booking;
    private Instant deadline;

    public CheckoutService(EventRepository repository) {
        this(repository, Clock.systemDefaultZone());
    }

    public CheckoutService(EventRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    public void releaseExpired() {
        repository.expireReservations(clock.instant());
    }

    public Instant reserve(Attendee attendee, UUID eventId, UUID tierId, int quantity, BigDecimal displayedPrice) {
        if (booking != null) throw new IllegalStateException("This checkout already has a booking.");
        if (attendee == null || attendee.getAccountStatus() != AccountStatus.ACTIVE)
            throw new IllegalArgumentException("An active attendee is required.");
        releaseExpired();
        Event event = repository.loadForBooking(eventId);
        validateEvent(event);
        for (TicketTier tier : event.getTicketTiers()) {
            if (tier.getId().equals(tierId)) {
                if (tier.getPrice().compareTo(displayedPrice) != 0)
                    throw new IllegalStateException("Price changed. Please reopen the event.");
                Booking pending = new Booking(attendee, event);
                pending.issueTickets(tier, quantity);
                deadline = clock.instant().plusSeconds(600);
                repository.reserve(pending, tier, deadline);
                booking = pending;
                return deadline;
            }
        }
        throw new IllegalArgumentException("Select an available ticket tier.");
    }

    private void validateEvent(Event event) {
        if (event.getStatus() != EventStatus.PUBLISHED
                || !event.getStartDateTime().isAfter(LocalDateTime.now(clock))) {
            throw new IllegalStateException("This event is no longer open for booking.");
        }
    }

    public boolean isPending() {
        return booking != null && booking.getStatus() == BookingStatus.PENDING;
    }

    private void checkOwner(Attendee attendee) {
        if (!isPending()) throw new IllegalStateException("No active reservation.");
        if (!booking.getAttendee().getId().equals(attendee.getId()))
            throw new IllegalStateException("This reservation belongs to another attendee.");
    }

    public Booking confirm(Attendee attendee, PaymentMethod method, boolean simulateFailure) {
        checkOwner(attendee);
        if (!clock.instant().isBefore(deadline)) {
            cancel(attendee);
            throw new IllegalStateException("Reservation expired.");
        }
        if (attendee.getAccountStatus() != AccountStatus.ACTIVE)
            throw new IllegalStateException("An active attendee is required.");
        validateEvent(booking.getEvent());
        BigDecimal total = booking.getTotalAmount();
        Payment payment = null;
        if (total.signum() > 0) {
            if (method == null) throw new IllegalArgumentException("Select a virtual payment method.");
            payment = new Payment(booking, total, method);
            if (simulateFailure) {
                payment.fail();
                repository.finish(booking, BookingStatus.CANCELLED, payment, clock.instant());
                booking.cancel();
                throw new IllegalStateException("Payment declined. Tickets released.");
            }
            payment.complete();
        }
        // Leave the live booking pending if the atomic save fails.
        repository.finish(booking, BookingStatus.CONFIRMED, payment, clock.instant());
        booking.confirm();
        return booking;
    }

    public void cancel(Attendee attendee) {
        checkOwner(attendee);
        if (clock.instant().isBefore(deadline)) {
            repository.finish(booking, BookingStatus.CANCELLED, null, clock.instant());
            booking.cancel();
        } else {
            releaseExpired();
            booking.expire();
        }
    }
}
