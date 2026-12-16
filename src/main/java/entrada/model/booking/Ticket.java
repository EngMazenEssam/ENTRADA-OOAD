package entrada.model.booking;

import entrada.enums.TicketStatus;
import entrada.model.event.TicketTier;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

public class Ticket {
    private final UUID id;
    private final TicketTier ticketTier;
    private TicketStatus status;
    private final LocalDateTime issuedAt;

    public Ticket(TicketTier ticketTier) {
        this.id = UUID.randomUUID();
        this.ticketTier = Objects.requireNonNull(ticketTier, "Ticket tier is required");
        this.status = TicketStatus.VALID;
        this.issuedAt = LocalDateTime.now();
    }
    public UUID getId() { return id; }
    public TicketTier getTicketTier() { return ticketTier; }
    public TicketStatus getStatus() { return status; }
    public LocalDateTime getIssuedAt() { return issuedAt; }
    public void markUsed() {
        if (status != TicketStatus.VALID) throw new IllegalStateException("Only valid tickets can be used");
        status = TicketStatus.USED;
    }
    public void cancel() {
        if (status == TicketStatus.USED) throw new IllegalStateException("Used tickets cannot be cancelled");
        status = TicketStatus.CANCELLED;
    }
}
