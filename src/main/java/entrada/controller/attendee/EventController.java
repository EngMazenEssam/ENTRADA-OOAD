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
    private Page detailsReturnPage = Page.EXPLORE_EVENTS;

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
        showIfAvailable(Page.PROFILE);
    }

    // Navigate from All Events / Itinerary -> Event Details
    public void openEventDetails(UUID eventId) {
        openEventDetailsFrom(eventId, Page.EXPLORE_EVENTS);
    }

    public void openEventDetailsFrom(UUID eventId, Page returnPage) {
        if (eventId == null || !isPageAvailable(Page.EVENT_DETAILS)) {
            return;
        }
        this.selectedEventId = eventId;
        this.detailsReturnPage = returnPage == null ? Page.EXPLORE_EVENTS : returnPage;
        sceneManager.showPage(Page.EVENT_DETAILS);
    }

    public EventData getSelectedEvent() {
        return selectedEventId == null ? null : eventService.getEventById(selectedEventId);
    }

    // Navigate from Event Details back to the page that opened it
    public void goBackFromDetails() {
        Page target = detailsReturnPage == null ? Page.EXPLORE_EVENTS : detailsReturnPage;
        showIfAvailable(target);
    }

    public void goBackToAllEvents() {
        goBackFromDetails();
    }

    public boolean isEventSaved(UUID eventId) {
        UUID userId = currentUserId();
        return userId != null && eventService.isEventSaved(userId, eventId);
    }

    public boolean toggleSaveEvent(UUID eventId) {
        UUID userId = currentUserId();
        return userId != null && eventService.toggleSaveEvent(userId, eventId);
    }

    public List<EventData> getSavedEvents() {
        UUID userId = currentUserId();
        if (userId == null || !userSession.canAccess(Page.ITINERARY)) {
            return List.of();
        }
        return eventService.getSavedEvents(userId);
    }

    public void moveSavedEvent(UUID eventId, int direction) {
        UUID userId = currentUserId();
        if (userId != null) {
            eventService.moveSavedEvent(userId, eventId, direction);
        }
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

    private UUID currentUserId() {
        return userSession.getCurrentUser() == null ? null : userSession.getCurrentUser().getId();
    }

    private boolean isPageAvailable(Page page) {
        return sceneManager.isPageRegistered(page) && sceneManager.canNavigateTo(page);
    }

    private void showIfAvailable(Page page) {
        if (isPageAvailable(page)) {
            sceneManager.showPage(page);
        }
    }
}
