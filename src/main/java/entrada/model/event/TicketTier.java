package entrada.model.event;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

public class TicketTier {
    private final UUID id;
    private String name;
    private BigDecimal price;
    private final int totalQuantity;
    private int availableQuantity;

    public TicketTier(String name, BigDecimal price, int totalQuantity) {
        this.id = UUID.randomUUID();
        this.name = requireText(name);
        this.price = validatePrice(price);
        if (totalQuantity <= 0) throw new IllegalArgumentException("Ticket quantity must be positive");
        this.totalQuantity = totalQuantity;
        this.availableQuantity = totalQuantity;
    }
    public UUID getId() { return id; }
    public String getName() { return name; }
    public BigDecimal getPrice() { return price; }
    public int getTotalQuantity() { return totalQuantity; }
    public int getAvailableQuantity() { return availableQuantity; }
    public void setName(String name) { this.name = requireText(name); }
    public void setPrice(BigDecimal price) { this.price = validatePrice(price); }
    public void reserve(int quantity) {
        validateQuantity(quantity);
        if (quantity > availableQuantity) throw new IllegalStateException("Not enough tickets available");
        availableQuantity -= quantity;
    }
    public void release(int quantity) {
        validateQuantity(quantity);
        if (availableQuantity + quantity > totalQuantity) throw new IllegalStateException("Cannot release more tickets than sold");
        availableQuantity += quantity;
    }
    private static void validateQuantity(int quantity) {
        if (quantity <= 0) throw new IllegalArgumentException("Ticket quantity must be positive");
    }
    private static BigDecimal validatePrice(BigDecimal price) {
        Objects.requireNonNull(price, "Price is required");
        if (price.signum() < 0) throw new IllegalArgumentException("Price cannot be negative");
        return price;
    }
    private static String requireText(String value) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Ticket tier name is required");
        return value.trim();
    }
}
