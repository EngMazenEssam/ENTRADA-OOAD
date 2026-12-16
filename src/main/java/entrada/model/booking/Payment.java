package entrada.model.booking;

import entrada.enums.PaymentMethod;
import entrada.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

public class Payment {
    private final UUID id;
    private final Booking booking;
    private final BigDecimal amount;
    private final PaymentMethod paymentMethod;
    private PaymentStatus status;
    private final LocalDateTime createdAt;
    private LocalDateTime completedAt;

    public Payment(Booking booking, BigDecimal amount, PaymentMethod paymentMethod) {
        this.id = UUID.randomUUID();
        this.booking = Objects.requireNonNull(booking, "Booking is required");
        this.amount = validateAmount(amount);
        this.paymentMethod = Objects.requireNonNull(paymentMethod, "Payment method is required");
        this.status = PaymentStatus.PENDING;
        this.createdAt = LocalDateTime.now();
    }
    public UUID getId() { return id; }
    public Booking getBooking() { return booking; }
    public BigDecimal getAmount() { return amount; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public PaymentStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void complete() {
        if (status != PaymentStatus.PENDING) throw new IllegalStateException("Only pending payments can be completed");
        status = PaymentStatus.COMPLETED;
        completedAt = LocalDateTime.now();
    }
    public void fail() {
        if (status != PaymentStatus.PENDING) throw new IllegalStateException("Only pending payments can fail");
        status = PaymentStatus.FAILED;
    }
    public void markRefunded() {
        if (status != PaymentStatus.COMPLETED) throw new IllegalStateException("Only completed payments can be refunded");
        status = PaymentStatus.REFUNDED;
    }
    private static BigDecimal validateAmount(BigDecimal amount) {
        Objects.requireNonNull(amount, "Payment amount is required");
        if (amount.signum() < 0) throw new IllegalArgumentException("Payment amount cannot be negative");
        return amount;
    }
}
