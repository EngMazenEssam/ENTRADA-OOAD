package entrada.ui.organizer;

import entrada.controller.organizer.OrganizerDashboardController;
import entrada.enums.EventCategory;
import entrada.navigation.SceneManager;
import entrada.service.DashboardService;
import entrada.session.UserSession;
import entrada.ui.components.NavigationBar;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

public class OrganizerDashboardPage {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM uuuu, HH:mm");
    private final SceneManager sceneManager;
    private final UserSession userSession;
    private final OrganizerDashboardController controller;

    public OrganizerDashboardPage(SceneManager sceneManager, UserSession userSession,
                                  OrganizerDashboardController controller) {
        this.sceneManager = Objects.requireNonNull(sceneManager, "Scene manager is required");
        this.userSession = Objects.requireNonNull(userSession, "User session is required");
        this.controller = Objects.requireNonNull(controller, "Dashboard controller is required");
    }

    public Parent getView() {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #f2f2f2;");
        root.setTop(new NavigationBar(sceneManager, userSession));
        root.setCenter(controller.isOrganizerSession()
                ? dashboardContent() : new Label("This dashboard is available to event organizers only."));
        return root;
    }

    private ScrollPane dashboardContent() {
        Label title = new Label("Organizer Dashboard");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");
        Label subtitle = new Label(controller.getOrganizerName());
        subtitle.setStyle("-fx-font-size: 14px; -fx-text-fill: #475569;");

        VBox content = new VBox(18, title, subtitle, summaryCards(), charts(), eventsTable());
        content.setPadding(new Insets(24));

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: #f2f2f2; -fx-background-color: #f2f2f2;");
        return scroll;
    }

    private HBox summaryCards() {
        return new HBox(12,
                statisticCard("Total Events", String.valueOf(controller.getTotalEventCount())),
                statisticCard("Published Events", String.valueOf(controller.getPublishedEventCount())),
                statisticCard("Total Revenue", "EGP " + formatMoney(controller.getTotalRevenue())));
    }

    private HBox charts() {
        return new HBox(18, monthlyCreatedChartSection(), eventsByCategoryChartSection());
    }

    private VBox monthlyCreatedChartSection() {
        CategoryAxis monthAxis = new CategoryAxis();
        NumberAxis countAxis = new NumberAxis();
        LineChart<String, Number> chart = new LineChart<>(monthAxis, countAxis);
        chart.setTitle("Monthly Events Created");
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.setPrefWidth(500);
        chart.setPrefHeight(300);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (Map.Entry<Month, Integer> entry : controller.getMonthlyEventsCreated().entrySet()) {
            series.getData().add(new XYChart.Data<>(entry.getKey().name().substring(0, 3), entry.getValue()));
        }
        chart.getData().add(series);
        return whiteSection(chart);
    }

    private VBox eventsByCategoryChartSection() {
        PieChart chart = new PieChart();
        chart.setTitle("My Events by Category");
        chart.setAnimated(false);
        chart.setPrefWidth(400);
        chart.setPrefHeight(300);
        for (Map.Entry<EventCategory, Integer> entry : controller.getEventsByCategory().entrySet()) {
            if (entry.getValue() != null && entry.getValue() > 0) {
                chart.getData().add(new PieChart.Data(entry.getKey().name(), entry.getValue()));
            }
        }
        VBox section = whiteSection(chart);
        if (chart.getData().isEmpty()) {
            section.getChildren().add(new Label("No events created yet."));
        }
        return section;
    }

    private VBox eventsTable() {
        Label heading = heading("My Events");
        TableView<DashboardService.OrganizerEventSummary> table = new TableView<>();
        table.setPlaceholder(new Label("You have not created any events yet."));
        table.setPrefHeight(260);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<DashboardService.OrganizerEventSummary, String> event =
                textColumn("Event", DashboardService.OrganizerEventSummary::title, 210);
        TableColumn<DashboardService.OrganizerEventSummary, String> date =
                textColumn("Date", summary -> formatDateTime(summary.eventDate()), 150);
        TableColumn<DashboardService.OrganizerEventSummary, String> venue =
                textColumn("Venue", DashboardService.OrganizerEventSummary::venueName, 150);
        TableColumn<DashboardService.OrganizerEventSummary, String> status =
                textColumn("Status", summary -> summary.status() == null ? "" : summary.status().name(), 100);
        TableColumn<DashboardService.OrganizerEventSummary, String> sold =
                textColumn("Tickets Sold", summary -> String.valueOf(summary.ticketsSold()), 100);
        TableColumn<DashboardService.OrganizerEventSummary, String> revenue =
                textColumn("Revenue", summary -> "EGP " + formatMoney(summary.revenue()), 110);

        table.getColumns().addAll(List.of(event, date, venue, status, sold, revenue));
        table.setItems(FXCollections.observableArrayList(controller.getManagedEventSummaries()));
        return whiteSection(heading, table);
    }

    private TableColumn<DashboardService.OrganizerEventSummary, String> textColumn(
            String title, Function<DashboardService.OrganizerEventSummary, String> value, double width) {
        TableColumn<DashboardService.OrganizerEventSummary, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new SimpleStringProperty(value.apply(cell.getValue())));
        column.setPrefWidth(width);
        return column;
    }

    private String formatDateTime(LocalDateTime value) {
        return value == null ? "" : value.format(DATE_FORMAT);
    }

    private VBox statisticCard(String name, String value) {
        Label valueLabel = new Label(value);
        valueLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
        VBox card = whiteSection(new Label(name), valueLabel);
        card.setPrefWidth(240);
        return card;
    }

    private VBox whiteSection(Node... nodes) {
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

    private String formatMoney(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(2).toPlainString();
    }
}
