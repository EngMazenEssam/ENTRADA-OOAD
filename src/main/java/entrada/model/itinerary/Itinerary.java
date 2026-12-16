package entrada.model.itinerary;

import entrada.model.event.Event;
import entrada.model.user.Attendee;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class Itinerary {
    private final UUID id;
    private final Attendee attendee;
    private final List<SavedEvent> savedEvents;

    public Itinerary(Attendee attendee) {
        this.id = UUID.randomUUID();
        this.attendee = Objects.requireNonNull(attendee, "Attendee is required");
        this.savedEvents = new ArrayList<>();
    }
    public UUID getId() { return id; }
    public Attendee getAttendee() { return attendee; }
    public List<SavedEvent> getSavedEvents() { return List.copyOf(savedEvents); }
    public void saveEvent(Event event) {
        Objects.requireNonNull(event, "Event is required");
        if (savedEvents.stream().anyMatch(saved -> saved.getEvent().getId().equals(event.getId())))
            throw new IllegalArgumentException("Event is already saved in this itinerary");
        savedEvents.add(new SavedEvent(attendee, event));
    }
    public void removeEvent(Event event) {
        Objects.requireNonNull(event, "Event is required");
        savedEvents.removeIf(saved -> saved.getEvent().getId().equals(event.getId()));
    }
}
