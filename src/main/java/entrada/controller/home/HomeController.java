package entrada.controller.home;

import entrada.enums.EventStatus;
import entrada.model.event.Event;
import entrada.navigation.Page;
import entrada.navigation.SceneManager;
import entrada.session.UserSession;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public class HomeController {
    private final SceneManager sceneManager;
    private final UserSession userSession;
    private final List<Event> events;

    public HomeController(SceneManager sceneManager, UserSession userSession, List<Event> events) {
        this.sceneManager = Objects.requireNonNull(sceneManager, "Scene manager is required");
        this.userSession = Objects.requireNonNull(userSession, "User session is required");
        this.events = List.copyOf(Objects.requireNonNull(events, "Events are required"));
    }

    public String getWelcomeName() {
        return userSession.isAuthenticated() ? userSession.getCurrentUser().getFullName() : "Guest";
    }

    public List<Event> getFeaturedEvents() {
        return publishedEvents().stream().limit(3).toList();
    }

    public List<Event> getUpcomingEvents() {
        return publishedEvents().stream()
                .filter(event -> event.getStartDateTime().isAfter(LocalDateTime.now()))
                .sorted(Comparator.comparing(Event::getStartDateTime))
                .limit(6)
                .toList();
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

    private List<Event> publishedEvents() {
        return events.stream().filter(event -> event.getStatus() == EventStatus.PUBLISHED)
                .sorted(Comparator.comparing(Event::getStartDateTime)).toList();
    }
}
