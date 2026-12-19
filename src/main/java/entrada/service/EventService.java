package entrada.service;

import entrada.enums.AccountStatus;
import entrada.enums.EventCategory;
import entrada.enums.EventStatus;
import entrada.model.event.Event;
import entrada.model.event.TicketTier;
import entrada.model.event.Venue;
import entrada.model.user.EventOrganizer;
import entrada.repository.EventRepository.EventData;
import entrada.repository.EventRepository.TierData;
import entrada.repository.IEventRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class EventService {
    private final IEventRepository eventRepository;

    public EventService(IEventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    public Event publish(EventOrganizer organizer, String title, String description, EventCategory category,
                         Venue venue, LocalDateTime start, LocalDateTime end, List<TicketTier> tiers) {
        requireActiveOrganizer(organizer);
        if (category == null || venue == null || start == null || end == null)
            throw new IllegalArgumentException("Choose a category, venue and both dates.");
        if (!start.isAfter(LocalDateTime.now()))
            throw new IllegalArgumentException("Choose a future start time.");
        if (tiers == null || tiers.isEmpty())
            throw new IllegalArgumentException("Add at least one ticket tier.");

        Event event = new Event(title, description, category, start, end, organizer, venue);
        addTiersToEvent(event, venue, tiers);
        event.publish();
        eventRepository.insert(event);
        return event;
    }

    private void addTiersToEvent(Event event, Venue venue, List<TicketTier> tiers) {
        long quantity = 0;
        for (TicketTier tier : tiers) {
            quantity += tier.getTotalQuantity();
            if (quantity > venue.getCapacity())
                throw new IllegalArgumentException("Ticket quantities exceed venue capacity.");
            event.addTicketTier(tier);
        }
    }

    public List<EventData> getPublishedEvents() {
        return eventRepository.findPublishedEvents();
    }

    public EventData getEventById(UUID eventId) {
        return eventRepository.findById(eventId);
    }

    public List<EventData> getEventsByOrganizer(UUID organizerId) {
        return eventRepository.findEventsByOrganizer(organizerId);
    }

    public record TierUpdate(UUID id, String name, BigDecimal price, int totalQuantity) {
    }

    public EventData updateEvent(EventOrganizer organizer, UUID eventId, String title, String description,
                                 EventCategory category, Venue venue, LocalDateTime start, LocalDateTime end,
                                 List<TierUpdate> tierUpdates) {
        requireActiveOrganizer(organizer);
        if (eventId == null)
            throw new IllegalArgumentException("Select an event to edit.");
        EventData existing = findEvent(eventId);
        validateEditOwnership(organizer, existing);
        validateEditableStatus(existing);
        if (category == null || venue == null || start == null || end == null)
            throw new IllegalArgumentException("Choose a category, venue and both dates.");
        if (!start.isAfter(LocalDateTime.now()))
            throw new IllegalArgumentException("Choose a future start time.");
        if (!end.isAfter(start))
            throw new IllegalArgumentException("Event end date must be after start date");
        String cleanTitle = requireText(title, "Event title");
        String cleanDescription = requireText(description, "Event description");
        if (tierUpdates == null || tierUpdates.isEmpty())
            throw new IllegalArgumentException("Add at least one ticket tier.");

        List<TierData> updatedTiers = buildUpdatedTiers(existing, venue, tierUpdates);
        EventData updated = new EventData(existing.getId(), cleanTitle, cleanDescription, category,
                start, end, existing.getOrganizerId(), existing.getOrganizerName(),
                venue.getName(), venue.getAddress(), venue.getCapacity(),
                existing.getStatus(), existing.getCreatedAt(), updatedTiers);
        eventRepository.updateEvent(updated);
        return eventRepository.findById(eventId);
    }

    private List<TierData> buildUpdatedTiers(EventData existing, Venue venue, List<TierUpdate> tierUpdates) {
        Map<UUID, TierData> existingTiers = tiersById(existing);
        Set<UUID> keptExistingIds = new HashSet<>();
        Set<UUID> seenIds = new HashSet<>();
        Set<String> seenNames = new HashSet<>();
        List<TierData> updatedTiers = new ArrayList<>();
        long totalQuantity = 0;

        for (TierUpdate input : tierUpdates) {
            TierData tier = buildUpdatedTier(input, existingTiers, keptExistingIds, seenIds, seenNames);
            totalQuantity += input.totalQuantity();
            if (totalQuantity > venue.getCapacity())
                throw new IllegalArgumentException("Ticket quantities exceed venue capacity.");
            updatedTiers.add(tier);
        }
        requireSoldTiersKept(existingTiers, keptExistingIds);
        return updatedTiers;
    }

    private TierData buildUpdatedTier(TierUpdate input, Map<UUID, TierData> existingTiers,
                                      Set<UUID> keptExistingIds, Set<UUID> seenIds, Set<String> seenNames) {
        if (input == null)
            throw new IllegalArgumentException("Ticket tier details are required.");
        String name = requireText(input.name(), "Ticket tier name");
        if (!seenNames.add(name.toLowerCase()))
            throw new IllegalArgumentException("A ticket tier with this name already exists");
        if (input.price() == null || input.price().signum() < 0)
            throw new IllegalArgumentException("Ticket price cannot be negative.");
        if (input.totalQuantity() <= 0)
            throw new IllegalArgumentException("Ticket quantity must be positive");

        if (input.id() == null) {
            return new TierData(UUID.randomUUID(), name, input.price(), input.totalQuantity(), input.totalQuantity());
        }
        TierData previous = existingTiers.get(input.id());
        if (previous == null)
            throw new IllegalArgumentException("Ticket tier does not belong to this event.");
        if (!seenIds.add(input.id()))
            throw new IllegalArgumentException("Ticket tier is duplicated.");
        int sold = soldQuantity(previous);
        if (input.totalQuantity() < sold)
            throw new IllegalArgumentException("Ticket quantity cannot be less than already sold tickets.");
        keptExistingIds.add(input.id());
        return new TierData(input.id(), name, input.price(), input.totalQuantity(), input.totalQuantity() - sold);
    }

    private Map<UUID, TierData> tiersById(EventData event) {
        Map<UUID, TierData> tiers = new HashMap<>();
        for (TierData tier : event.getTicketTiers()) {
            if (tier.getId() != null) tiers.put(tier.getId(), tier);
        }
        return tiers;
    }

    private void requireSoldTiersKept(Map<UUID, TierData> existingTiers, Set<UUID> keptExistingIds) {
        for (TierData previous : existingTiers.values()) {
            if (soldQuantity(previous) > 0 && !keptExistingIds.contains(previous.getId()))
                throw new IllegalArgumentException("Cannot remove a ticket tier that already has sold tickets.");
        }
    }

    private int soldQuantity(TierData tier) {
        return tier.getTotalQuantity() - tier.getAvailableQuantity();
    }

    public void checkInTicket(EventOrganizer organizer, UUID eventId, UUID ticketId) {
        requireActiveOrganizer(organizer);
        if (eventId == null || ticketId == null)
            throw new IllegalArgumentException("Select an event and enter a ticket ID.");
        EventData event = findEvent(eventId);
        if (!organizer.getId().equals(event.getOrganizerId()))
            throw new IllegalArgumentException("You can only check in tickets for your own events.");
        eventRepository.checkInTicket(organizer.getId(), eventId, ticketId);
    }

    private EventData findEvent(UUID eventId) {
        EventData event = eventRepository.findById(eventId);
        if (event == null)
            throw new IllegalArgumentException("Event not found.");
        return event;
    }

    private void validateEditOwnership(EventOrganizer organizer, EventData event) {
        if (!organizer.getId().equals(event.getOrganizerId()))
            throw new IllegalArgumentException("You can only edit your own events.");
    }

    private void validateEditableStatus(EventData event) {
        if (event.getStatus() != EventStatus.DRAFT && event.getStatus() != EventStatus.PUBLISHED)
            throw new IllegalStateException("Completed or cancelled events cannot be edited.");
    }

    private void requireActiveOrganizer(EventOrganizer organizer) {
        if (organizer == null || organizer.getAccountStatus() != AccountStatus.ACTIVE)
            throw new IllegalArgumentException("Sign in as an active organizer.");
    }

    private String requireText(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required");
        return value.trim();
    }

    // FR-03: Simple step-by-step filtering using a for loop
    public List<EventData> filterEvents(List<EventData> events,
                                        String keyword,
                                        EventCategory category,
                                        String priceFilter,
                                        String location,
                                        LocalDate fromDate,
                                        LocalDate toDate) {
        List<EventData> result = new ArrayList<>();
        String search = keyword == null ? "" : keyword.trim().toLowerCase();
        String loc = location == null ? "" : location.trim().toLowerCase();
        String price = priceFilter == null ? "ALL" : priceFilter.toUpperCase();

        for (EventData event : events) {
            if (matchesFilters(event, search, category, price, loc, fromDate, toDate)) {
                result.add(event);
            }
        }
        return result;
    }

    private boolean matchesFilters(EventData event, String search, EventCategory category,
                                   String price, String location, LocalDate fromDate, LocalDate toDate) {
        return matchesKeyword(event, search)
                && matchesCategory(event, category)
                && matchesPrice(event, price)
                && matchesLocation(event, location)
                && matchesDateRange(event, fromDate, toDate);
    }

    private boolean matchesKeyword(EventData event, String search) {
        return search.isEmpty()
                || containsIgnoreCase(event.getTitle(), search)
                || containsIgnoreCase(event.getVenueName(), search)
                || containsIgnoreCase(event.getDescription(), search);
    }

    private boolean matchesCategory(EventData event, EventCategory category) {
        return category == null || event.getCategory() == category;
    }

    private boolean matchesPrice(EventData event, String price) {
        if ("FREE".equals(price)) return event.isFree();
        if ("PAID".equals(price)) return !event.isFree() && !event.getTicketTiers().isEmpty();
        return true;
    }

    private boolean matchesLocation(EventData event, String location) {
        return location.isEmpty()
                || containsIgnoreCase(event.getVenueAddress(), location)
                || containsIgnoreCase(event.getVenueName(), location);
    }

    private boolean matchesDateRange(EventData event, LocalDate fromDate, LocalDate toDate) {
        if (event.getStartDateTime() == null) return true;
        LocalDate eventDate = event.getStartDateTime().toLocalDate();
        return (fromDate == null || !eventDate.isBefore(fromDate))
                && (toDate == null || !eventDate.isAfter(toDate));
    }

    private boolean containsIgnoreCase(String text, String lowerCaseQuery) {
        return text != null && text.toLowerCase().contains(lowerCaseQuery);
    }

    public String getStatusBadge(EventData event) {
        return event.getStatusBadge();
    }

    public boolean isFree(EventData event) {
        return event.isFree();
    }

    public BigDecimal getStartingPrice(EventData event) {
        return event.getStartingPrice();
    }

    // FR-04: Save / Unsave event
    public boolean isEventSaved(UUID attendeeId, UUID eventId) {
        return eventRepository.isEventSaved(attendeeId, eventId);
    }

    public boolean toggleSaveEvent(UUID attendeeId, UUID eventId) {
        if (eventRepository.isEventSaved(attendeeId, eventId)) {
            eventRepository.removeSavedEvent(attendeeId, eventId);
            return false; // now unsaved
        }
        eventRepository.saveEvent(attendeeId, eventId);
        return true; // now saved
    }

    public List<EventData> getSavedEvents(UUID attendeeId) {
        if (attendeeId == null) {
            return List.of();
        }
        List<EventData> saved = new ArrayList<>();
        for (UUID eventId : eventRepository.findSavedEventIds(attendeeId)) {
            EventData event = eventRepository.findById(eventId);
            if (event != null) {
                saved.add(event);
            }
        }
        return saved;
    }

    public void moveSavedEvent(UUID attendeeId, UUID eventId, int direction) {
        if (attendeeId == null || eventId == null || direction == 0) {
            return;
        }
        List<UUID> ids = new ArrayList<>(eventRepository.findSavedEventIds(attendeeId));
        int index = ids.indexOf(eventId);
        if (index < 0) {
            return;
        }
        int target = index + (direction < 0 ? -1 : 1);
        if (target < 0 || target >= ids.size()) {
            return;
        }
        UUID other = ids.get(target);
        ids.set(target, ids.get(index));
        ids.set(index, other);
        eventRepository.reorderSavedEvents(attendeeId, ids);
    }
}
