package entrada.controller.home;

import entrada.controller.attendee.EventController;
import entrada.enums.Role;
import entrada.model.user.EventOrganizer;
import entrada.navigation.Page;
import entrada.navigation.SceneManager;
import entrada.repository.EventRepository.EventData;
import entrada.service.EventService;
import entrada.session.UserSession;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Controller for the shared, authenticated home page. */
public class HomeController {
    private final SceneManager sceneManager;
    private final UserSession userSession;
    private final EventService eventService;
    private final EventController eventController;

    public HomeController(SceneManager sceneManager, UserSession userSession,
                          EventService eventService, EventController eventController) {
        this.sceneManager = Objects.requireNonNull(sceneManager, "Scene manager is required");
        this.userSession = Objects.requireNonNull(userSession, "User session is required");
        this.eventService = Objects.requireNonNull(eventService, "Event service is required");
        this.eventController = Objects.requireNonNull(eventController, "Event controller is required");
    }
    public String getWelcomeName() {
        return userSession.isAuthenticated() ? userSession.getCurrentUser().getFullName() : "Guest";
    }

    public boolean isOrganizer() {
        return userSession.hasRole(Role.EVENT_ORGANIZER);
    }

    public String getHomeHint() {
        return isOrganizer()
                ? "Track your events, manage ticket sales, and keep your listings up to date."
                : "Discover events, build your itinerary, and manage your ENTRADA experience.";
    }

    public List<EventData> getFeaturedEvents() {
        return publishedUpcomingEvents().stream().limit(3).toList();
    }

    public List<EventData> getUpcomingEvents() {
        return publishedUpcomingEvents().stream().limit(6).toList();
    }

    public boolean canNavigateTo(Page page) {
        return sceneManager.isPageRegistered(page) && sceneManager.canNavigateTo(page);
    }

    public SceneManager getSceneManager() {
        return sceneManager;
    }

    public UserSession getUserSession() {
        return userSession;
    }

    public void navigateTo(Page page) {
        if (canNavigateTo(page)) {
            sceneManager.showPage(page);
        }
    }

    public void openEventDetails(UUID eventId) {
        if (eventId != null && canNavigateTo(Page.EVENT_DETAILS)) {
            eventController.openEventDetailsFrom(eventId, Page.HOME);
        }
    }

    private List<EventData> publishedUpcomingEvents() {
        LocalDateTime now = LocalDateTime.now();
        UUID organizerId = currentOrganizerId();
        return eventService.getPublishedEvents().stream()
                .filter(event -> isUpcoming(event, now))
                .filter(event -> organizerId == null || organizerId.equals(event.getOrganizerId()))
                .sorted(Comparator.comparing(EventData::getStartDateTime))
                .toList();
    }

    private UUID currentOrganizerId() {
        return userSession.isAuthenticated() && userSession.getCurrentUser() instanceof EventOrganizer organizer
                ? organizer.getId() : null;
    }

    private boolean isUpcoming(EventData event, LocalDateTime now) {
        return event.getStartDateTime() != null && event.getStartDateTime().isAfter(now);
    }
}
