package entrada.controller.home;

import entrada.enums.EventStatus;
import entrada.model.event.Event;
import entrada.navigation.Page;
import entrada.navigation.SceneManager;
import entrada.session.UserSession;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

public class HomeController {
    private final SceneManager sceneManager;
    private final UserSession userSession;
    private List<Event> events;

    public HomeController(SceneManager sceneManager, UserSession userSession, List<Event> events) {
        this.sceneManager = Objects.requireNonNull(sceneManager, "Scene manager is required");
        this.userSession = Objects.requireNonNull(userSession, "User session is required");
        this.events = List.copyOf(Objects.requireNonNull(events, "Events are required"));
    }

    public String getWelcomeName() {
        return userSession.isAuthenticated() ? userSession.getCurrentUser().getFullName() : "Guest";
    }

    public List<Event> getFeaturedEvents() {
        return publishedUpcomingEvents().stream().limit(3).toList();
    }

    public List<Event> getUpcomingEvents() {
        return publishedUpcomingEvents().stream()
                .limit(6)
                .toList();
    }

    /** Replaces the page data after shared repositories load fresh JSON data. */
    public void updateEvents(Collection<Event> events) {
        this.events = List.copyOf(Objects.requireNonNull(events, "Events are required"));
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
        if (canNavigateTo(page)) sceneManager.showPage(page);
    }

    private List<Event> publishedUpcomingEvents() {
        LocalDateTime now = LocalDateTime.now();
        return events.stream()
                .filter(event -> event.getStatus() == EventStatus.PUBLISHED)
                .filter(event -> event.getStartDateTime().isAfter(now))
                .sorted(Comparator.comparing(Event::getStartDateTime)).toList();
    }
}
