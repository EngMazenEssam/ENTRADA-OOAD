package entrada.ui.admin;

import entrada.controller.admin.AdminDashboardController;
import entrada.enums.EventStatus;
import entrada.enums.Role;
import entrada.navigation.Page;
import entrada.navigation.SceneManager;
import entrada.service.DashboardService;
import entrada.session.UserSession;
import entrada.ui.components.NavigationBar;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.Map;
import java.util.Objects;

public class AdminDashboardPage {
    private final SceneManager sceneManager;
    private final UserSession userSession;
    private final AdminDashboardController controller;

    public AdminDashboardPage(SceneManager sceneManager, UserSession userSession, AdminDashboardController controller) {
        this.sceneManager = Objects.requireNonNull(sceneManager, "Scene manager is required");
        this.userSession = Objects.requireNonNull(userSession, "User session is required");
        this.controller = Objects.requireNonNull(controller, "Dashboard controller is required");
    }

    public Parent getView() {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #f2f2f2;");
        root.setTop(new NavigationBar(sceneManager, userSession));
        if (!controller.isAdministratorSession()) {
            root.setCenter(new Label("This dashboard is available to administrators only."));
            return root;
        }

        DashboardService.SystemStatistics statistics = controller.getStatistics();
        VBox content = new VBox(18);
        content.setPadding(new Insets(24));
        Label title = new Label("Administrator Dashboard");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");
        content.getChildren().addAll(title, statisticsGrid(statistics), userRoleChart(statistics),
                eventStatusSummary(statistics), managementButtons());

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: #f2f2f2; -fx-background-color: #f2f2f2;");
        root.setCenter(scroll);
        return root;
    }

    private GridPane statisticsGrid(DashboardService.SystemStatistics statistics) {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.add(statisticCard("Total Registered Users", statistics.totalUsers()), 0, 0);
        grid.add(statisticCard("Total Attendees", statistics.totalAttendees()), 1, 0);
        grid.add(statisticCard("Total Organizers", statistics.totalOrganizers()), 2, 0);
        grid.add(statisticCard("Total Events", statistics.totalEvents()), 0, 1);
        grid.add(statisticCard("Registered Venues", statistics.registeredVenues()), 1, 1);
        grid.add(statisticCard("Total Bookings", statistics.totalBookings()), 2, 1);
        return grid;
    }

    private VBox userRoleChart(DashboardService.SystemStatistics statistics) {
        PieChart chart = new PieChart();
        chart.setTitle("Registered Users by Role");
        chart.setAnimated(false);
        chart.setPrefHeight(300);
        for (Map.Entry<Role, Integer> entry : statistics.usersByRole().entrySet()) {
            chart.getData().add(new PieChart.Data(entry.getKey().name(), entry.getValue()));
        }
        return whiteSection(chart);
    }

    private VBox eventStatusSummary(DashboardService.SystemStatistics statistics) {
        VBox section = whiteSection(heading("Event Status Summary"));
        for (EventStatus status : EventStatus.values()) {
            section.getChildren().add(new Label(status.name() + ": " + statistics.eventsByStatus().get(status)));
        }
        return section;
    }

    private HBox managementButtons() {
        HBox actions = new HBox(10);
        actions.getChildren().add(managementButton("Manage Users", Page.MANAGE_USERS));
        actions.getChildren().add(managementButton("Manage Venues", Page.MANAGE_VENUES));
        return actions;
    }

    private Button managementButton(String text, Page page) {
        Button button = new Button(text);
        boolean available = sceneManager.isPageRegistered(page) && sceneManager.canNavigateTo(page);
        button.setDisable(!available);
        button.setOnAction(event -> {
            if (sceneManager.isPageRegistered(page) && sceneManager.canNavigateTo(page)) sceneManager.showPage(page);
        });
        return button;
    }

    private VBox statisticCard(String name, int value) {
        Label amount = new Label(String.valueOf(value));
        amount.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
        VBox card = whiteSection(new Label(name), amount);
        card.setPrefWidth(220);
        return card;
    }

    private VBox whiteSection(javafx.scene.Node... nodes) {
        VBox section = new VBox(10, nodes);
        section.setPadding(new Insets(16));
        section.setStyle("-fx-background-color: white;");
        return section;
    }

    private Label heading(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        return label;
    }
}
