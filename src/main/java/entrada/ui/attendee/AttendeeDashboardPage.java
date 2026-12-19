package entrada.ui.attendee;

import entrada.controller.attendee.AttendeeDashboardController;
import entrada.enums.EventCategory;
import entrada.service.DashboardService;
import entrada.navigation.SceneManager;
import entrada.session.UserSession;
import entrada.ui.components.NavigationBar;
import entrada.ui.components.VirtualQr;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.Month;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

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
        content.getChildren().addAll(title, summaryCards(), charts(), upcomingBookingsTable(), qrCodesSection());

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
        TableView<DashboardService.UpcomingBooking> table = new TableView<>();
        table.setPlaceholder(new Label("No upcoming bookings."));
        table.setPrefHeight(230);

        TableColumn<DashboardService.UpcomingBooking, String> event =
                textColumn("Event", DashboardService.UpcomingBooking::eventName, 220);
        TableColumn<DashboardService.UpcomingBooking, String> date =
                textColumn("Date", booking -> booking.eventDate().format(DATE_FORMAT), 160);
        TableColumn<DashboardService.UpcomingBooking, String> ticket =
                textColumn("Ticket", booking -> booking.tierName() + " x " + booking.quantity(), 150);
        TableColumn<DashboardService.UpcomingBooking, String> status =
                textColumn("Status", booking -> booking.status().name(), 110);
        TableColumn<DashboardService.UpcomingBooking, String> price =
                textColumn("Total Price", booking -> formatMoney(booking.totalPrice()), 110);

        table.getColumns().addAll(List.of(event, date, ticket, status, price, qrColumn()));
        table.setItems(FXCollections.observableArrayList(controller.getUpcomingBookings()));
        return whiteSection(heading, table);
    }

    private TableColumn<DashboardService.UpcomingBooking, String> textColumn(
            String title, Function<DashboardService.UpcomingBooking, String> value, double width) {
        TableColumn<DashboardService.UpcomingBooking, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new SimpleStringProperty(value.apply(cell.getValue())));
        column.setPrefWidth(width);
        return column;
    }

    private TableColumn<DashboardService.UpcomingBooking, Void> qrColumn() {
        TableColumn<DashboardService.UpcomingBooking, Void> qr = new TableColumn<>("QR");
        qr.setPrefWidth(100);
        qr.setCellFactory(column -> qrCell());
        return qr;
    }

    private TableCell<DashboardService.UpcomingBooking, Void> qrCell() {
        Button show = new Button("Show QR");
        TableCell<DashboardService.UpcomingBooking, Void> cell = new TableCell<>() {
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : show);
            }
        };
        show.setOnAction(event -> showQrDialog(cell.getTableView().getItems().get(cell.getIndex())));
        return cell;
    }

    private VBox qrCodesSection() {
        VBox section = whiteSection(heading("Your Ticket QR Codes"));
        List<DashboardService.UpcomingBooking> bookings = controller.getUpcomingBookings();
        if (bookings.isEmpty()) {
            section.getChildren().add(new Label("Reserve a ticket to see its virtual QR code here."));
            return section;
        }
        FlowPane cards = new FlowPane(14, 14);
        for (DashboardService.UpcomingBooking booking : bookings) {
            cards.getChildren().add(qrCard(booking));
        }
        section.getChildren().add(cards);
        return section;
    }

    private VBox qrCard(DashboardService.UpcomingBooking booking) {
        VirtualQr qr = new VirtualQr(120, booking.qrValue());
        Label event = new Label(booking.eventName());
        event.setWrapText(true);
        event.setStyle("-fx-font-weight: bold; -fx-text-fill: #0F172A;");
        Label details = new Label(booking.tierName() + " x " + booking.quantity()
                + " | " + booking.status() + " | " + formatMoney(booking.totalPrice()));
        details.setWrapText(true);
        Label code = new Label("Code: " + booking.qrValue());
        code.setWrapText(true);
        code.setStyle("-fx-font-size: 11px; -fx-text-fill: #475569;");

        VBox card = new VBox(8, qr, event, details, code);
        card.setPadding(new Insets(12));
        card.setPrefWidth(180);
        card.setAlignment(Pos.TOP_CENTER);
        card.setStyle("-fx-border-color: #CBD5E1; -fx-border-radius: 8; -fx-background-color: #F8FAFC; -fx-background-radius: 8;");
        return card;
    }

    private void showQrDialog(DashboardService.UpcomingBooking booking) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Virtual Ticket QR");
        alert.setHeaderText(booking.eventName());
        VirtualQr qr = new VirtualQr(240, booking.qrValue());
        Label details = new Label(booking.tierName() + " x " + booking.quantity()
                + "\nTicket code: " + booking.qrValue()
                + "\nStatus: " + booking.status()
                + "\nDate: " + booking.eventDate().format(DATE_FORMAT));
        details.setWrapText(true);
        VBox content = new VBox(10, qr, details);
        content.setAlignment(Pos.CENTER);
        alert.getDialogPane().setContent(content);
        alert.showAndWait();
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
        return value.setScale(2).toPlainString();
    }
}
