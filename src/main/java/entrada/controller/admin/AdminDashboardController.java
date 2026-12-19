package entrada.controller.admin;

import entrada.model.booking.Booking;
import entrada.model.event.Event;
import entrada.model.event.Venue;
import entrada.model.user.User;
import entrada.service.DashboardService;
import entrada.session.UserSession;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

/** Supplies system-wide dashboard values to the administrator UI. */
public class AdminDashboardController {
    private final UserSession userSession;
    private final DashboardService dashboardService;
    private List<User> users;
    private List<Event> events;
    private List<Venue> venues;
    private List<Booking> bookings;

    public AdminDashboardController(UserSession userSession, DashboardService dashboardService, Collection<User> users,
                                    Collection<Event> events, Collection<Venue> venues, Collection<Booking> bookings) {
        this.userSession = Objects.requireNonNull(userSession, "User session is required");
        this.dashboardService = Objects.requireNonNull(dashboardService, "Dashboard service is required");
        this.users = List.copyOf(users);
        this.events = List.copyOf(events);
        this.venues = List.copyOf(venues);
        this.bookings = List.copyOf(bookings);
    }

    /** Replaces dashboard data after shared repositories load fresh JSON data. */
    public void updateData(Collection<User> users, Collection<Event> events, Collection<Venue> venues,
                           Collection<Booking> bookings) {
        this.users = List.copyOf(Objects.requireNonNull(users, "Users are required"));
        this.events = List.copyOf(Objects.requireNonNull(events, "Events are required"));
        this.venues = List.copyOf(Objects.requireNonNull(venues, "Venues are required"));
        this.bookings = List.copyOf(Objects.requireNonNull(bookings, "Bookings are required"));
    }

    public boolean isAdministratorSession() {
        return userSession.isAuthenticated()
                && userSession.getCurrentUser().getRole() == entrada.enums.Role.SYSTEM_ADMINISTRATOR;
    }

    public DashboardService.SystemStatistics getStatistics() {
        if (!isAdministratorSession()) throw new IllegalStateException("An administrator session is required");
        DashboardService.JsonSystemStatistics statistics = dashboardService.getSystemStatisticsFromStorage();
        return new DashboardService.SystemStatistics(statistics.totalUsers(), statistics.totalAttendees(),
                statistics.totalOrganizers(), statistics.totalEvents(), statistics.registeredVenues(),
                statistics.totalBookings(), statistics.usersByRole(), statistics.eventsByStatus());
    }
}
