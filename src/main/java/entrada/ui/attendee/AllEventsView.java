package entrada.ui.attendee;

import entrada.controller.attendee.EventController;
import entrada.enums.EventCategory;
import entrada.repository.EventRepository.EventData;
import entrada.ui.components.NavigationBar;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class AllEventsView {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm");
    private static final String PRIMARY_BTN = "-fx-background-color: #2563EB; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 6; -fx-padding: 6 14 6 14; -fx-cursor: hand;";
    private static final String PRIMARY_BTN_HOVER = "-fx-background-color: #1D4ED8; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 6; -fx-padding: 6 14 6 14; -fx-cursor: hand;";
    private static final String GHOST_BTN = "-fx-background-color: #E2E8F0; -fx-text-fill: #334155; -fx-background-radius: 6; -fx-padding: 6 14 6 14; -fx-cursor: hand;";
    private static final String GHOST_BTN_HOVER = "-fx-background-color: #CBD5E1; -fx-text-fill: #0F172A; -fx-background-radius: 6; -fx-padding: 6 14 6 14; -fx-cursor: hand;";
    private static final String CARD = "-fx-border-color: #CBD5E1; -fx-background-color: white; -fx-border-radius: 8; -fx-background-radius: 8; -fx-effect: dropshadow(three-pass-box, rgba(15,23,42,0.08), 4, 0, 0, 2);";
    private static final String CARD_HOVER = "-fx-border-color: #2563EB; -fx-background-color: #F8FBFF; -fx-border-radius: 8; -fx-background-radius: 8; -fx-effect: dropshadow(three-pass-box, rgba(37,99,235,0.18), 6, 0, 0, 3);";

    private final EventController controller;
    private List<EventData> allEvents;
    private VBox eventsListBox;
    private Label countLabel;

    public AllEventsView(EventController controller) {
        this.controller = controller;
    }

    public Parent getView() {
        allEvents = controller.loadPublishedEvents();

        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #F8FAFC;");

        // Top section: Title + Filters
        Label title = new Label("Explore Events");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");
        countLabel = new Label();
        countLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #475569;");

        TextField searchField = new TextField();
        searchField.setPromptText("Search by name or venue");
        searchField.setPrefWidth(230);
        searchField.setTooltip(new Tooltip("Matches title, venue, or description"));

        TextField locationField = new TextField();
        locationField.setPromptText("Location / city");
        locationField.setPrefWidth(170);

        ComboBox<String> categoryBox = new ComboBox<>();
        categoryBox.getItems().add("ALL");
        for (EventCategory c : EventCategory.values()) {
            categoryBox.getItems().add(c.name());
        }
        categoryBox.setValue("ALL");

        ComboBox<String> priceBox = new ComboBox<>();
        priceBox.getItems().addAll("ALL", "FREE", "PAID");
        priceBox.setValue("ALL");

        DatePicker fromDate = new DatePicker();
        fromDate.setPromptText("From date");

        DatePicker toDate = new DatePicker();
        toDate.setPromptText("To date");

        categoryBox.setPrefWidth(150);
        priceBox.setPrefWidth(110);
        fromDate.setPrefWidth(150);
        toDate.setPrefWidth(150);

        Button filterBtn = new Button("Apply Filter");
        filterBtn.setStyle(PRIMARY_BTN);
        filterBtn.setOnMouseEntered(e -> filterBtn.setStyle(PRIMARY_BTN_HOVER));
        filterBtn.setOnMouseExited(e -> filterBtn.setStyle(PRIMARY_BTN));

        Button resetBtn = new Button("Reset");
        resetBtn.setStyle(GHOST_BTN);
        resetBtn.setOnMouseEntered(e -> resetBtn.setStyle(GHOST_BTN_HOVER));
        resetBtn.setOnMouseExited(e -> resetBtn.setStyle(GHOST_BTN));

        HBox row1 = new HBox(8, searchField, locationField, categoryBox, priceBox);
        HBox row2 = new HBox(8, fromDate, toDate, filterBtn, resetBtn);
        row1.setAlignment(Pos.CENTER_LEFT);
        row2.setAlignment(Pos.CENTER_LEFT);
        VBox topBox = new VBox(10, title, countLabel, row1, row2);
        topBox.setPadding(new Insets(0, 0, 14, 0));
        NavigationBar navigationBar = new NavigationBar(
                controller.getSceneManager(),
                controller.getUserSession());
        root.setTop(new VBox(navigationBar, topBox));

        // Center section: Scrollable list of event cards
        eventsListBox = new VBox(10);
        ScrollPane scrollPane = new ScrollPane(eventsListBox);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        root.setCenter(scrollPane);

        // Button actions
        filterBtn.setOnAction(e -> {
            EventCategory selectedCat = "ALL".equals(categoryBox.getValue())
                    ? null
                    : EventCategory.valueOf(categoryBox.getValue());

            List<EventData> filtered = controller.filterEvents(
                    allEvents,
                    searchField.getText(),
                    selectedCat,
                    priceBox.getValue(),
                    locationField.getText(),
                    fromDate.getValue(),
                    toDate.getValue()
            );
            showEvents(filtered);
        });

        resetBtn.setOnAction(e -> {
            searchField.clear();
            locationField.clear();
            categoryBox.setValue("ALL");
            priceBox.setValue("ALL");
            fromDate.setValue(null);
            toDate.setValue(null);
            showEvents(allEvents);
        });

        showEvents(allEvents);
        return root;
    }

    private void showEvents(List<EventData> events) {
        eventsListBox.getChildren().clear();
        countLabel.setText(events.size() + " event(s) found");

        if (events.isEmpty()) {
            Label empty = new Label("No events found. Try adjusting your filters.");
            empty.setStyle("-fx-text-fill: #64748B; -fx-font-size: 14px; -fx-padding: 24 0 0 0;");
            eventsListBox.getChildren().add(empty);
            return;
        }

        for (EventData event : events) {
            VBox card = new VBox(7);
            card.setPadding(new Insets(14));
            card.setStyle(CARD);
            card.setOnMouseEntered(e -> card.setStyle(CARD_HOVER));
            card.setOnMouseExited(e -> card.setStyle(CARD));

            Label nameLabel = new Label(event.getTitle());
            nameLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");

            String badge = event.getStatusBadge();
            Label badgeLabel = new Label("[" + badge + "]");
            badgeLabel.setStyle(badgeStyle(badge));

            Label infoLabel = new Label(
                    event.getCategory().name() + " | "
                            + event.getStartDateTime().format(DATE_FMT) + " | "
                            + event.getVenueName()
            );
            infoLabel.setStyle("-fx-text-fill: #475569; -fx-font-size: 13px;");

            BigDecimal startPrice = event.getStartingPrice();
            String priceText = startPrice.compareTo(BigDecimal.ZERO) == 0
                    ? "Free"
                    : "From EGP " + startPrice.toPlainString();
            Label priceLabel = new Label(priceText);
            priceLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #047857;");

            Button detailsBtn = new Button("View Details");
            detailsBtn.setStyle(PRIMARY_BTN);
            detailsBtn.setAccessibleText("View details for " + event.getTitle());
            detailsBtn.setOnMouseEntered(e -> detailsBtn.setStyle(PRIMARY_BTN_HOVER));
            detailsBtn.setOnMouseExited(e -> detailsBtn.setStyle(PRIMARY_BTN));
            detailsBtn.setOnAction(e -> controller.openEventDetails(event.getId()));

            HBox header = new HBox(10, nameLabel, badgeLabel);
            HBox footer = new HBox(12, priceLabel, detailsBtn);
            header.setAlignment(Pos.CENTER_LEFT);
            footer.setAlignment(Pos.CENTER_LEFT);
            card.getChildren().addAll(header, infoLabel, footer);

            eventsListBox.getChildren().add(card);
        }
    }

    private String badgeStyle(String badge) {
        String color = switch (badge) {
            case "Free" -> "#047857";
            case "Selling Fast" -> "#B45309";
            case "Sold Out", "No Tickets" -> "#B91C1C";
            default -> "#1D4ED8";
        };
        return "-fx-font-weight: bold; -fx-text-fill: " + color + ";";
    }
}
