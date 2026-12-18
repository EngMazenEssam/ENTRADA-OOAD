package entrada.ui.attendee;

import entrada.controller.attendee.AttendeeDashboardController;
import entrada.enums.EventCategory;
import entrada.service.DashboardService;
import entrada.navigation.SceneManager;
import entrada.session.UserSession;
import entrada.ui.components.NavigationBar;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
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
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.Month;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Objects;

public class AttendeeDashboardPage {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM uuuu, HH:mm");
    private final SceneManager sceneManager;
    private final UserSession userSession;
    private final AttendeeDashboardController controller;

    public AttendeeDashboardPage(SceneManager sceneManager, UserSession userSession,
                                 AttendeeDashboardController controller) {
        this.sceneManager = Objects.requireNonNull(sceneManager, "Scene manager is required");
        this.userSession = Objects.requireNonNull(userSession, "User session is required");
        this.controller = Objects.requireNonNull(controller, "Dashboard controller is required");
    }

    public Parent getView() {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #f2f2f2;");
        root.setTop(new NavigationBar(sceneManager, userSession));
        if (!controller.isAttendeeSession()) {
            root.setCenter(new Label("This dashboard is available to attendees only."));
            return root;
        }

        VBox content = new VBox(18);
        content.setPadding(new Insets(24));
        Label title = new Label("Attendee Dashboard");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");
        content.getChildren().addAll(title, summaryCards(), charts(), upcomingBookingsTable());

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: #f2f2f2; -fx-background-color: #f2f2f2;");
        root.setCenter(scroll);
        return root;
    }

    private HBox summaryCards() {
        HBox cards = new HBox(12,
                statisticCard("Upcoming Bookings", String.valueOf(controller.getUpcomingBookingCount())),
                statisticCard("Total Saved Events", String.valueOf(controller.getSavedEventCount())),
                statisticCard("Total Spending", formatMoney(controller.getTotalSpending())));
        return cards;
    }

    private HBox charts() {
        HBox charts = new HBox(18, attendanceChartSection(), savedEventsChartSection());
        return charts;
    }

    private VBox attendanceChartSection() {
        CategoryAxis monthAxis = new CategoryAxis();
        NumberAxis countAxis = new NumberAxis();
        LineChart<String, Number> chart = new LineChart<>(monthAxis, countAxis);
        chart.setTitle("Monthly Events Attended");
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.setPrefWidth(500);
        chart.setPrefHeight(300);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (Map.Entry<Month, Integer> entry : controller.getMonthlyAttendance().entrySet()) {
            series.getData().add(new XYChart.Data<>(entry.getKey().name().substring(0, 3), entry.getValue()));
        }
        chart.getData().add(series);
        return whiteSection(chart);
    }

    private VBox savedEventsChartSection() {
        PieChart chart = new PieChart();
        chart.setTitle("Saved Events by Category");
        chart.setAnimated(false);
        chart.setPrefWidth(400);
        chart.setPrefHeight(300);
        for (Map.Entry<EventCategory, Integer> entry : controller.getSavedEventsByCategory().entrySet()) {
            chart.getData().add(new PieChart.Data(entry.getKey().name(), entry.getValue()));
        }
        VBox section = whiteSection(chart);
        if (chart.getData().isEmpty()) section.getChildren().add(new Label("No saved events yet."));
        return section;
    }

    private VBox upcomingBookingsTable() {
        Label heading = heading("Upcoming Bookings");
        TableView<DashboardService.BookingSummary> table = new TableView<>();
        table.setPlaceholder(new Label("No upcoming bookings."));
        table.setPrefHeight(220);

        TableColumn<DashboardService.BookingSummary, String> event = new TableColumn<>("Event");
        event.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue().eventName()));
        event.setPrefWidth(300);
        TableColumn<DashboardService.BookingSummary, String> date = new TableColumn<>("Date");
        date.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(
                cell.getValue().eventDate().format(DATE_FORMAT)));
        date.setPrefWidth(200);
        TableColumn<DashboardService.BookingSummary, String> status = new TableColumn<>("Status");
        status.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue().status().name()));
        status.setPrefWidth(130);
        TableColumn<DashboardService.BookingSummary, String> price = new TableColumn<>("Total Price");
        price.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(formatMoney(cell.getValue().totalPrice())));
        price.setPrefWidth(130);
        table.getColumns().add(event);
        table.getColumns().add(date);
        table.getColumns().add(status);
        table.getColumns().add(price);
        table.setItems(FXCollections.observableArrayList(controller.getUpcomingBookings()));
        return whiteSection(heading, table);
    }

    private VBox statisticCard(String name, String value) {
        Label valueLabel = new Label(value);
        valueLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
        VBox card = whiteSection(new Label(name), valueLabel);
        card.setPrefWidth(240);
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

    private String formatMoney(BigDecimal value) {
        return value.setScale(2).toPlainString();
    }
}
