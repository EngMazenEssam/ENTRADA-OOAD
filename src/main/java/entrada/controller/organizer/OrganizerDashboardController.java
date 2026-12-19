package entrada.controller.organizer;

import entrada.enums.AccountStatus;
import entrada.enums.EventCategory;
import entrada.enums.Role;
import entrada.model.user.EventOrganizer;
import entrada.service.DashboardService;
import entrada.session.UserSession;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class OrganizerDashboardController {
    private final UserSession userSession;
    private final DashboardService dashboardService;

    public OrganizerDashboardController(UserSession userSession, DashboardService dashboardService) {
        this.userSession = Objects.requireNonNull(userSession, "User session is required");
        this.dashboardService = Objects.requireNonNull(dashboardService, "Dashboard service is required");
    }

    public boolean isOrganizerSession() {
        return currentOrganizerOrNull() != null
                && currentOrganizerOrNull().getAccountStatus() == AccountStatus.ACTIVE
                && userSession.hasRole(Role.EVENT_ORGANIZER);
    }

    public String getOrganizerName() {
        if (!isOrganizerSession()) {
            return "";
        }
        EventOrganizer organizer = currentOrganizerOrNull();
        String organization = organizer.getOrganizationName();
        return organization == null || organization.isBlank() ? organizer.getFullName() : organization;
    }

    public int getTotalEventCount() {
        return statistics().totalEvents();
    }

    public int getPublishedEventCount() {
        return statistics().publishedEvents();
    }

    public int getTicketsSoldCount() {
        return statistics().ticketsSold();
    }

    public BigDecimal getTotalRevenue() {
        return statistics().totalRevenue();
    }

    public Map<Month, Integer> getMonthlyEventsCreated() {
        return statistics().monthlyEventsCreated();
    }

    public Map<EventCategory, Integer> getEventsByCategory() {
        return statistics().eventsByCategory();
    }

    public List<DashboardService.OrganizerEventSummary> getManagedEventSummaries() {
        if (!isOrganizerSession()) {
            return List.of();
        }
        return dashboardService.getOrganizerEventSummariesFromStorage(currentOrganizer().getId());
    }

    private EventOrganizer currentOrganizerOrNull() {
        return userSession.getCurrentUser() instanceof EventOrganizer organizer ? organizer : null;
    }

    private DashboardService.OrganizerStatistics statistics() {
        if (!isOrganizerSession()) {
            return new DashboardService.OrganizerStatistics(0, 0, 0, BigDecimal.ZERO, Map.of(), Map.of());
        }
        return dashboardService.getOrganizerStatistics(currentOrganizer().getId(), LocalDateTime.now());
    }

    private EventOrganizer currentOrganizer() {
        if (!isOrganizerSession()) {
            throw new IllegalStateException("An organizer session is required");
        }
        return currentOrganizerOrNull();
    }
}
