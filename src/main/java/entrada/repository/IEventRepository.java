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
}
