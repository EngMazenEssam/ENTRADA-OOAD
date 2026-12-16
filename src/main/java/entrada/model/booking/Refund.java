package entrada.model.booking;

import entrada.enums.RefundStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

public class Refund {
    private final UUID id;
    private final Payment payment;
    private final BigDecimal amount;
    private RefundStatus status;
    private final LocalDateTime requestedAt;
    private LocalDateTime completedAt;

    public Refund(Payment payment, BigDecimal amount) {
        this.id = UUID.randomUUID();
        this.payment = Objects.requireNonNull(payment, "Payment is required");
        Objects.requireNonNull(amount, "Refund amount is required");
        if (amount.signum() < 0 || amount.compareTo(payment.getAmount()) > 0)
            throw new IllegalArgumentException("Refund amount must be between zero and the payment amount");
        this.amount = amount;
        this.status = RefundStatus.PENDING;
        this.requestedAt = LocalDateTime.now();
    }
    public UUID getId() { return id; }
    public Payment getPayment() { return payment; }
    public BigDecimal getAmount() { return amount; }
    public RefundStatus getStatus() { return status; }
    public LocalDateTime getRequestedAt() { return requestedAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void approve() { if (status != RefundStatus.PENDING) throw new IllegalStateException("Only pending refunds can be approved"); status = RefundStatus.APPROVED; }
    public void reject() { if (status != RefundStatus.PENDING) throw new IllegalStateException("Only pending refunds can be rejected"); status = RefundStatus.REJECTED; }
    public void complete() {
        if (status != RefundStatus.APPROVED) throw new IllegalStateException("Only approved refunds can be completed");
        payment.markRefunded();
        status = RefundStatus.COMPLETED;
        completedAt = LocalDateTime.now();
    }
}
