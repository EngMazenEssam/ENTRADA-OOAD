package entrada.model.event;

import entrada.enums.EventCategory;
import entrada.enums.EventStatus;
import entrada.model.user.EventOrganizer;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class Event {
    private final UUID id;
    private String title;
    private String description;
    private EventCategory category;
    private LocalDateTime startDateTime;
    private LocalDateTime endDateTime;
    private final EventOrganizer organizer;
    private Venue venue;
    private EventStatus status;
    private final LocalDateTime createdAt;
    private final List<TicketTier> ticketTiers;

    public Event(String title, String description, EventCategory category, LocalDateTime startDateTime,
                 LocalDateTime endDateTime, EventOrganizer organizer, Venue venue) {
        this.id = UUID.randomUUID();
        this.title = requireText(title, "Event title");
        this.description = requireText(description, "Event description");
        this.category = Objects.requireNonNull(category, "Category is required");
        setDateRange(startDateTime, endDateTime);
        this.organizer = Objects.requireNonNull(organizer, "Organizer is required");
        this.venue = Objects.requireNonNull(venue, "Venue is required");
        this.status = EventStatus.DRAFT;
        this.createdAt = LocalDateTime.now();
        this.ticketTiers = new ArrayList<>();
    }
    public UUID getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public EventCategory getCategory() { return category; }
    public LocalDateTime getStartDateTime() { return startDateTime; }
    public LocalDateTime getEndDateTime() { return endDateTime; }
    public EventOrganizer getOrganizer() { return organizer; }
    public Venue getVenue() { return venue; }
    public EventStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public List<TicketTier> getTicketTiers() { return List.copyOf(ticketTiers); }
    public void setTitle(String title) { this.title = requireText(title, "Event title"); }
    public void setDescription(String description) { this.description = requireText(description, "Event description"); }
    public void setCategory(EventCategory category) { this.category = Objects.requireNonNull(category, "Category is required"); }
    public void setVenue(Venue venue) { this.venue = Objects.requireNonNull(venue, "Venue is required"); }
    public void reschedule(LocalDateTime startDateTime, LocalDateTime endDateTime) { setDateRange(startDateTime, endDateTime); }
    public void addTicketTier(TicketTier ticketTier) {
        Objects.requireNonNull(ticketTier, "Ticket tier is required");
        if (ticketTiers.stream().anyMatch(tier -> tier.getName().equalsIgnoreCase(ticketTier.getName())))
            throw new IllegalArgumentException("A ticket tier with this name already exists");
        ticketTiers.add(ticketTier);
    }
    public boolean hasTicketTier(TicketTier ticketTier) { return ticketTiers.contains(ticketTier); }
    public void publish() { if (status != EventStatus.DRAFT) throw new IllegalStateException("Only draft events can be published"); status = EventStatus.PUBLISHED; }
    public void cancel() { if (status == EventStatus.COMPLETED) throw new IllegalStateException("Completed events cannot be cancelled"); status = EventStatus.CANCELLED; }
    public void complete() { if (status != EventStatus.PUBLISHED) throw new IllegalStateException("Only published events can be completed"); status = EventStatus.COMPLETED; }
    private void setDateRange(LocalDateTime start, LocalDateTime end) {
        this.startDateTime = Objects.requireNonNull(start, "Start date is required");
        this.endDateTime = Objects.requireNonNull(end, "End date is required");
        if (!end.isAfter(start)) throw new IllegalArgumentException("Event end date must be after start date");
    }
    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required");
        return value.trim();
    }
}
