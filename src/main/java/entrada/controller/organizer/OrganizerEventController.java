package entrada.controller.organizer;

import entrada.enums.AccountStatus;
import entrada.enums.EventCategory;
import entrada.enums.Role;
import entrada.model.event.Venue;
import entrada.model.user.EventOrganizer;
import entrada.navigation.Page;
import entrada.navigation.SceneManager;
import entrada.repository.EventRepository.EventData;
import entrada.service.EventService;
import entrada.service.EventService.TierUpdate;
import entrada.session.UserSession;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class OrganizerEventController {
    private static final String PRICE_PATTERN = "[0-9]+(\\.[0-9]{1,2})?";
    private final SceneManager sceneManager;
    private final EventService eventService;
    private UUID selectedEventId;

    public OrganizerEventController(SceneManager sceneManager, EventService eventService) {
        this.sceneManager = Objects.requireNonNull(sceneManager, "Scene manager is required");
        this.eventService = Objects.requireNonNull(eventService, "Event service is required");
    }

    public boolean isOrganizerSession() {
        UserSession session = sceneManager.getUserSession();
        if (!session.isAuthenticated() || !(session.getCurrentUser() instanceof EventOrganizer organizer)) {
            return false;
        }
        return organizer.getAccountStatus() == AccountStatus.ACTIVE
                && session.hasRole(Role.EVENT_ORGANIZER);
    }

    public List<EventData> getManagedEvents() {
        if (!isOrganizerSession()) {
            return List.of();
        }
        return eventService.getEventsByOrganizer(currentOrganizer().getId());
    }

    public void openCreateEvent() {
        showPageIfAvailable(Page.CREATE_EVENT);
    }

    public void openEventsList() {
        showPageIfAvailable(Page.MANAGE_EVENTS);
    }

    public void prepareEdit(UUID eventId) {
        if (!isOrganizerSession()) {
            throw new IllegalStateException("Organizer login required.");
        }
        if (eventId == null) {
            throw new IllegalArgumentException("Select an event to edit.");
        }
        EventData event = eventService.getEventById(eventId);
        if (event == null) {
            throw new IllegalArgumentException("Event not found.");
        }
        if (!currentOrganizer().getId().equals(event.getOrganizerId())) {
            throw new IllegalArgumentException("You can only edit your own events.");
        }
        if (!isPageAvailable(Page.EDIT_EVENT)) {
            throw new IllegalStateException("Event editing is not available yet.");
        }
        selectedEventId = eventId;
        sceneManager.showPage(Page.EDIT_EVENT);
    }

    public EventData getEditingEvent() {
        if (!isOrganizerSession() || selectedEventId == null) {
            return null;
        }
        return ownedEventOrNull(selectedEventId);
    }

    public EventData saveEdit(String title, String description, EventCategory category,
                              String venueName, String address, String capacity,
                              LocalDate startDate, String startTime, LocalDate endDate, String endTime,
                              List<TierDraft> tiers) {
        if (selectedEventId == null) {
            throw new IllegalStateException("Select an event from Manage Events first.");
        }
        Venue venue = new Venue(venueName, address, parsePositiveInt(capacity, "Enter a whole number for capacity."));
        LocalDateTime start = dateTime(startDate, startTime);
        LocalDateTime end = dateTime(endDate, endTime);
        List<TierUpdate> updates = buildTierUpdates(tiers);
        return eventService.updateEvent(currentOrganizer(), selectedEventId, title, description, category,
                venue, start, end, updates);
    }

    public void cancelEdit() {
        openEventsList();
    }

    private List<TierUpdate> buildTierUpdates(List<TierDraft> tiers) {
        if (tiers == null) {
            throw new IllegalArgumentException("Add at least one ticket tier.");
        }
        List<TierUpdate> updates = new ArrayList<>();
        for (TierDraft draft : tiers) {
            if (draft != null) {
                updates.add(toTierUpdate(draft));
            }
        }
        return updates;
    }

    private TierUpdate toTierUpdate(TierDraft draft) {
        String name = draft.name() == null ? "" : draft.name().trim();
        String priceText = draft.price() == null ? "" : draft.price().trim();
        if (!priceText.matches(PRICE_PATTERN)) {
            throw new IllegalArgumentException("Enter a non-negative EGP price with up to two decimal places.");
        }
        int quantity = parsePositiveInt(draft.quantity(), "Enter a positive whole number of tickets.");
        return new TierUpdate(draft.id(), name, new BigDecimal(priceText), quantity);
    }

    private EventData ownedEventOrNull(UUID eventId) {
        EventData event = eventService.getEventById(eventId);
        return event != null && currentOrganizer().getId().equals(event.getOrganizerId()) ? event : null;
    }

    private void showPageIfAvailable(Page page) {
        if (isPageAvailable(page)) {
            sceneManager.showPage(page);
        }
    }

    private boolean isPageAvailable(Page page) {
        return sceneManager.isPageRegistered(page) && sceneManager.canNavigateTo(page);
    }

    private int parsePositiveInt(String value, String message) {
        try {
            int parsed = Integer.parseInt(value == null ? "" : value.trim());
            if (parsed <= 0) {
                throw new IllegalArgumentException(message);
            }
            return parsed;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(message);
        }
    }

    private LocalDateTime dateTime(LocalDate date, String time) {
        if (date == null) {
            throw new IllegalArgumentException("Select both dates.");
        }
        try {
            return date.atTime(LocalTime.parse(time == null ? "" : time.trim()));
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Enter times in 24-hour HH:mm format.");
        }
    }

    private EventOrganizer currentOrganizer() {
        if (!isOrganizerSession()) {
            throw new IllegalStateException("Organizer login required.");
        }
        return (EventOrganizer) sceneManager.getUserSession().getCurrentUser();
    }

    public record TierDraft(UUID id, String name, String price, String quantity) {
    }
}
