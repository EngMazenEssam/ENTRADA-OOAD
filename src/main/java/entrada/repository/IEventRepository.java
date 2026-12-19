package entrada.repository;

import entrada.model.event.Event;
import entrada.repository.EventRepository.EventData;

import java.util.List;
import java.util.UUID;

public interface IEventRepository {

    void insert(Event event);

    List<EventData> findPublishedEvents();

    EventData findById(UUID eventId);

    boolean isEventSaved(UUID attendeeId, UUID eventId);

    void saveEvent(UUID attendeeId, UUID eventId);

    void removeSavedEvent(UUID attendeeId, UUID eventId);

    default List<UUID> findSavedEventIds(UUID attendeeId) {
        return List.of();
    }

    default void reorderSavedEvents(UUID attendeeId, List<UUID> eventIds) {
    }

    default List<EventData> findEventsByOrganizer(UUID organizerId) {
        if (organizerId == null) {
            return List.of();
        }
        return findPublishedEvents().stream()
                .filter(event -> organizerId.equals(event.getOrganizerId()))
                .toList();
    }

    default void updateEvent(EventData event) {
        throw new UnsupportedOperationException("Event editing is not supported.");
    }

    default void checkInTicket(UUID organizerId, UUID eventId, UUID ticketId) {
        throw new UnsupportedOperationException("Ticket check-in is not supported.");
    }
}
