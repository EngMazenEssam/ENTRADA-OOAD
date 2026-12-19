package entrada.controller.organizer;

import entrada.enums.EventCategory;
import entrada.model.event.TicketTier;
import entrada.model.event.Venue;
import entrada.model.user.EventOrganizer;
import entrada.navigation.Page;
import entrada.navigation.SceneManager;
import entrada.service.EventService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class CreateEventController {
    private final SceneManager scenes;
    private final EventService service;
    private final List<TicketTier> tiers = new ArrayList<>();

    public CreateEventController(SceneManager scenes, EventService service) {
        this.scenes = scenes;
        this.service = service;
    }

    public TicketTier addTier(String name, String price, String quantity) {
        try {
            for (TicketTier tier : tiers) {
                if (tier.getName().equalsIgnoreCase(name.trim()))
                    throw new IllegalArgumentException("This tier name already exists.");
            }
            if (!price.trim().matches("[0-9]+(\\.[0-9]{1,2})?"))
                throw new IllegalArgumentException("Enter a non-negative EGP price with up to two decimal places.");
            TicketTier tier = new TicketTier(name, new BigDecimal(price.trim()), Integer.parseInt(quantity.trim()));
            tiers.add(tier);
            return tier;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Enter a whole number of tickets.");
        }
    }

    public void removeTier(TicketTier tier) {
        tiers.remove(tier);
    }

    private LocalDateTime dateTime(LocalDate day, String time) {
        if (day == null) throw new IllegalArgumentException("Select both dates.");
        try {
            return day.atTime(LocalTime.parse(time.trim()));
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Enter times in 24-hour HH:mm format.");
        }
    }

    public void publish(String title, String description, EventCategory category,
                        String venueName, String address, String capacity,
                        LocalDate start, String from, LocalDate end, String to) {
        if (!scenes.canNavigateTo(Page.CREATE_EVENT)) throw new IllegalStateException("Organizer login required.");
        EventOrganizer organizer = (EventOrganizer) scenes.getUserSession().getCurrentUser();
        try {
            Venue venue = new Venue(venueName, address, Integer.parseInt(capacity.trim()));
            service.publish(organizer, title, description, category, venue,
                    dateTime(start, from), dateTime(end, to), tiers);
            tiers.clear();
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Enter a whole number for capacity.");
        }
    }

    public void logout() {
        scenes.getUserSession().logout();
        scenes.showPage(Page.LOGIN);
    }

    public SceneManager getSceneManager() {
        return scenes;
    }
}
