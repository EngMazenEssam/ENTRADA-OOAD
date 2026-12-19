package entrada.controller.attendee;

import entrada.enums.EventCategory;
import entrada.navigation.Page;
import entrada.navigation.SceneManager;
import entrada.repository.EventRepository.EventData;
import entrada.service.EventService;
import entrada.session.UserSession;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public class EventController {
    private final EventService eventService;
    private final SceneManager sceneManager;
    private final UserSession userSession;

    private UUID selectedEventId;
    private UUID selectedTierId;

    public EventController(EventService eventService, SceneManager sceneManager, UserSession userSession) {
        this.eventService = eventService;
        this.sceneManager = sceneManager;
        this.userSession = userSession;
    }

    public List<EventData> loadPublishedEvents() {
        return eventService.getPublishedEvents();
    }

    public List<EventData> filterEvents(List<EventData> events,
                                        String keyword,
                                        EventCategory category,
                                        String priceFilter,
                                        String location,
                                        LocalDate fromDate,
                                        LocalDate toDate) {
        return eventService.filterEvents(events, keyword, category, priceFilter, location, fromDate, toDate);
    }

    public String getStatusBadge(EventData event) {
        return eventService.getStatusBadge(event);
    }

    public BigDecimal getStartingPrice(EventData event) {
        return eventService.getStartingPrice(event);
    }

    public void openProfile() {
        if (sceneManager.isPageRegistered(Page.PROFILE)
                && sceneManager.canNavigateTo(Page.PROFILE)) {
            sceneManager.showPage(Page.PROFILE);
        }
    }

    // Navigate from All Events -> Event Details
    public void openEventDetails(UUID eventId) {
        if (eventId == null || !sceneManager.isPageRegistered(Page.EVENT_DETAILS)
                || !sceneManager.canNavigateTo(Page.EVENT_DETAILS)) {
            return;
        }
        this.selectedEventId = eventId;
        sceneManager.showPage(Page.EVENT_DETAILS);
    }

    public EventData getSelectedEvent() {
        if (selectedEventId == null) {
            return null;
        }
        return eventService.getEventById(selectedEventId);
    }

    // Navigate from Event Details -> All Events
    public void goBackToAllEvents() {
        if (sceneManager.isPageRegistered(Page.EXPLORE_EVENTS)
                && sceneManager.canNavigateTo(Page.EXPLORE_EVENTS)) {
            sceneManager.showPage(Page.EXPLORE_EVENTS);
        }
    }

    public boolean isEventSaved(UUID eventId) {
        if (userSession.getCurrentUser() == null) {
            return false;
        }
        return eventService.isEventSaved(userSession.getCurrentUser().getId(), eventId);
    }

    public boolean toggleSaveEvent(UUID eventId) {
        if (userSession.getCurrentUser() == null) {
            return false;
        }
        return eventService.toggleSaveEvent(userSession.getCurrentUser().getId(), eventId);
    }

    // Navigate from Event Details -> Checkout (when teammate registers Page.CHECKOUT)
    public void goToCheckout(UUID eventId, UUID tierId) {
        this.selectedEventId = eventId;
        this.selectedTierId = tierId;
        if (sceneManager.isPageRegistered(Page.CHECKOUT)) {
            sceneManager.showPage(Page.CHECKOUT);
        }
    }

    public UUID getSelectedEventId() {
        return selectedEventId;
    }

    public UUID getSelectedTierId() {
        return selectedTierId;
    }

    public SceneManager getSceneManager() {
        return sceneManager;
    }

    public UserSession getUserSession() {
        return userSession;
    }
}
