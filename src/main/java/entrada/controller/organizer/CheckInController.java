package entrada.controller.organizer;

import entrada.enums.AccountStatus;
import entrada.enums.Role;
import entrada.model.user.EventOrganizer;
import entrada.navigation.SceneManager;
import entrada.repository.EventRepository.EventData;
import entrada.service.EventService;
import entrada.session.UserSession;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class CheckInController {
    private final SceneManager sceneManager;
    private final EventService eventService;

    public CheckInController(SceneManager sceneManager, EventService eventService) {
        this.sceneManager = Objects.requireNonNull(sceneManager, "Scene manager is required");
        this.eventService = Objects.requireNonNull(eventService, "Event service is required");
    }

    public boolean isOrganizerSession() {
        UserSession session = sceneManager.getUserSession();
        return session.isAuthenticated()
                && session.getCurrentUser() instanceof EventOrganizer organizer
                && organizer.getAccountStatus() == AccountStatus.ACTIVE
                && session.hasRole(Role.EVENT_ORGANIZER);
    }

    public List<EventData> getOrganizerEvents() {
        if (!isOrganizerSession()) {
            return List.of();
        }
        return eventService.getEventsByOrganizer(currentOrganizer().getId());
    }

    public String checkIn(UUID eventId, String ticketIdText) {
        if (eventId == null) {
            throw new IllegalArgumentException("Select an event.");
        }
        UUID ticketId;
        try {
            ticketId = UUID.fromString(ticketIdText == null ? "" : ticketIdText.trim());
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Enter a valid ticket ID.");
        }
        eventService.checkInTicket(currentOrganizer(), eventId, ticketId);
        return "Ticket checked in successfully.";
    }

    private EventOrganizer currentOrganizer() {
        if (!isOrganizerSession()) {
            throw new IllegalStateException("Organizer login required.");
        }
        return (EventOrganizer) sceneManager.getUserSession().getCurrentUser();
    }
}
