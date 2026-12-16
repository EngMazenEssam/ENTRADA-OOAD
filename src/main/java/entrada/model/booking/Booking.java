package entrada.model.booking;

import entrada.enums.BookingStatus;
import entrada.model.event.Event;
import entrada.model.event.TicketTier;
import entrada.model.user.Attendee;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class Booking {
    private final UUID id;
    private final Attendee attendee;
    private final Event event;
    private BookingStatus status;
    private final LocalDateTime createdAt;
    private final List<Ticket> tickets;

    public Booking(Attendee attendee, Event event) {
        this.id = UUID.randomUUID();
        this.attendee = Objects.requireNonNull(attendee, "Attendee is required");
        this.event = Objects.requireNonNull(event, "Event is required");
        this.status = BookingStatus.PENDING;
        this.createdAt = LocalDateTime.now();
        this.tickets = new ArrayList<>();
    }
    public UUID getId() { return id; }
    public Attendee getAttendee() { return attendee; }
    public Event getEvent() { return event; }
    public BookingStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public List<Ticket> getTickets() { return List.copyOf(tickets); }
    public BigDecimal getTotalAmount() {
        return tickets.stream().map(ticket -> ticket.getTicketTier().getPrice()).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
    public void issueTickets(TicketTier ticketTier, int quantity) {
        Objects.requireNonNull(ticketTier, "Ticket tier is required");
        if (status != BookingStatus.PENDING) throw new IllegalStateException("Tickets can only be issued for pending bookings");
        if (quantity <= 0) throw new IllegalArgumentException("Ticket quantity must be positive");
        if (!event.hasTicketTier(ticketTier)) throw new IllegalArgumentException("Ticket tier does not belong to this event");
        ticketTier.reserve(quantity);
        for (int i = 0; i < quantity; i++) tickets.add(new Ticket(ticketTier));
    }
    public void confirm() {
        if (tickets.isEmpty()) throw new IllegalStateException("A booking needs at least one ticket before confirmation");
        if (status != BookingStatus.PENDING) throw new IllegalStateException("Only pending bookings can be confirmed");
        status = BookingStatus.CONFIRMED;
    }
    public void cancel() {
        if (status == BookingStatus.CANCELLED) return;
        if (status == BookingStatus.CONFIRMED || status == BookingStatus.PENDING) {
            for (Ticket ticket : tickets) {
                if (ticket.getStatus() == entrada.enums.TicketStatus.VALID) {
                    ticket.cancel();
                    ticket.getTicketTier().release(1);
                }
            }
            status = BookingStatus.CANCELLED;
            return;
        }
        throw new IllegalStateException("This booking cannot be cancelled");
    }
    public void expire() {
        if (status != BookingStatus.PENDING) throw new IllegalStateException("Only pending bookings can expire");
        cancel();
        status = BookingStatus.EXPIRED;
    }
}
