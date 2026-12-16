package entrada.model.event;

import java.util.UUID;

public class Venue {
    private final UUID id;
    private String name;
    private String address;
    private int capacity;

    public Venue(String name, String address, int capacity) {
        this.id = UUID.randomUUID();
        this.name = requireText(name, "Venue name");
        this.address = requireText(address, "Venue address");
        setCapacity(capacity);
    }
    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getAddress() { return address; }
    public int getCapacity() { return capacity; }
    public void setName(String name) { this.name = requireText(name, "Venue name"); }
    public void setAddress(String address) { this.address = requireText(address, "Venue address"); }
    public void setCapacity(int capacity) {
        if (capacity <= 0) throw new IllegalArgumentException("Venue capacity must be positive");
        this.capacity = capacity;
    }
    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required");
        return value.trim();
    }
}
