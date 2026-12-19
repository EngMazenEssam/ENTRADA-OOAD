package entrada.controller.booking;

import entrada.controller.attendee.EventController;
import entrada.enums.PaymentMethod;
import entrada.model.user.Attendee;
import entrada.navigation.Page;
import entrada.navigation.SceneManager;
import entrada.repository.EventRepository.EventData;
import entrada.repository.EventRepository.TierData;
import entrada.service.CheckoutService;

import java.time.Instant;
import java.util.UUID;

public class CheckoutController {
    private final SceneManager scenes;
    private final EventController events;
    private final CheckoutService service;
    private final UUID eventId;
    private final UUID tierId;

    public CheckoutController(SceneManager scenes, EventController events, CheckoutService service) {
        this.scenes = scenes;
        this.events = events;
        this.service = service;
        eventId = events.getSelectedEventId();
        tierId = events.getSelectedTierId();
    }

    public Attendee attendee() {
        if (!scenes.canNavigateTo(Page.CHECKOUT)) throw new IllegalStateException("Sign in as an attendee.");
        return (Attendee) scenes.getUserSession().getCurrentUser();
    }

    public EventData event() {
        EventData event = events.getSelectedEvent();
        if (event == null) throw new IllegalStateException("Event unavailable.");
        return event;
    }

    public TierData tier(EventData event) {
        for (TierData tier : event.getTicketTiers()) {
            if (tier.getId().equals(tierId)) return tier;
        }
        throw new IllegalStateException("Ticket tier unavailable.");
    }

    public Instant reserve(TierData tier, int quantity) {
        return service.reserve(attendee(), eventId, tierId, quantity, tier.getPrice());
    }

    public UUID confirm(PaymentMethod method, boolean decline) {
        return service.confirm(attendee(), method, decline).getId();
    }

    public boolean pending() {
        return service.isPending();
    }

    public void cancel() {
        if (pending()) service.cancel(attendee());
    }

    public void back() {
        cancel();
        events.openEventDetails(eventId);
    }

    public SceneManager getSceneManager() {
        return scenes;
    }
}
