package entrada.model.itinerary;

import entrada.model.event.Event;
import entrada.model.user.Attendee;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

public class SavedEvent {
    private final UUID id;
    private final Attendee attendee;
    private final Event event;
    private final LocalDateTime savedAt;

    public SavedEvent(Attendee attendee, Event event) {
        this.id = UUID.randomUUID();
        this.attendee = Objects.requireNonNull(attendee, "Attendee is required");
        this.event = Objects.requireNonNull(event, "Event is required");
        this.savedAt = LocalDateTime.now();
    }
    public UUID getId() { return id; }
    public Attendee getAttendee() { return attendee; }
    public Event getEvent() { return event; }
    public LocalDateTime getSavedAt() { return savedAt; }
}
