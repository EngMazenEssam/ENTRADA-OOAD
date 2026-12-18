package entrada.service;

import entrada.enums.EventCategory;
import entrada.repository.EventRepository.EventData;
import entrada.repository.IEventRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class EventService {
    private final IEventRepository eventRepository;

    public EventService(IEventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    public List<EventData> getPublishedEvents() {
        return eventRepository.findPublishedEvents();
    }

    public EventData getEventById(UUID eventId) {
        return eventRepository.findById(eventId);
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
            // 1. Keyword check (title, venue name, or description)
            if (!search.isEmpty()
                    && !containsIgnoreCase(event.getTitle(), search)
                    && !containsIgnoreCase(event.getVenueName(), search)
                    && !containsIgnoreCase(event.getDescription(), search)) {
                continue;
            }

            // 2. Category check
            if (category != null && event.getCategory() != category) {
                continue;
            }

            // 3. Price check (FREE / PAID / ALL)
            if ("FREE".equals(price) && !event.isFree()) {
                continue;
            }
            if ("PAID".equals(price) && (event.isFree() || event.getTicketTiers().isEmpty())) {
                continue;
            }

            // 4. Location check
            if (!loc.isEmpty()
                    && !containsIgnoreCase(event.getVenueAddress(), loc)
                    && !containsIgnoreCase(event.getVenueName(), loc)) {
                continue;
            }

            // 5. Date range check
            if (event.getStartDateTime() != null) {
                LocalDate eventDate = event.getStartDateTime().toLocalDate();
                if (fromDate != null && eventDate.isBefore(fromDate)) {
                    continue;
                }
                if (toDate != null && eventDate.isAfter(toDate)) {
                    continue;
                }
            }

            result.add(event);
        }
        return result;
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
}
