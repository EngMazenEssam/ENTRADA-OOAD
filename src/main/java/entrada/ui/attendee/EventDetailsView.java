package entrada.ui.attendee;

import entrada.controller.attendee.EventController;
import entrada.enums.Role;
import entrada.repository.EventRepository.EventData;
import entrada.repository.EventRepository.TierData;
import entrada.ui.components.NavigationBar;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;

public class EventDetailsView {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final String PRIMARY_BTN = "-fx-background-color: #2563EB; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 6; -fx-padding: 6 14 6 14; -fx-cursor: hand;";
    private static final String PRIMARY_BTN_HOVER = "-fx-background-color: #1D4ED8; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 6; -fx-padding: 6 14 6 14; -fx-cursor: hand;";
    private static final String GHOST_BTN = "-fx-background-color: #E2E8F0; -fx-text-fill: #334155; -fx-background-radius: 6; -fx-padding: 6 14 6 14; -fx-cursor: hand;";
    private static final String GHOST_BTN_HOVER = "-fx-background-color: #CBD5E1; -fx-text-fill: #0F172A; -fx-background-radius: 6; -fx-padding: 6 14 6 14; -fx-cursor: hand;";
    private static final String SAVED_BTN = "-fx-background-color: #16A34A; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 6; -fx-padding: 6 14 6 14; -fx-cursor: hand;";
    private static final String SAVED_BTN_HOVER = "-fx-background-color: #15803D; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 6; -fx-padding: 6 14 6 14; -fx-cursor: hand;";
    private static final String TIER_ROW = "-fx-border-color: #CBD5E1; -fx-background-color: white; -fx-border-radius: 8; -fx-background-radius: 8;";
    private static final String TIER_ROW_HOVER = "-fx-border-color: #2563EB; -fx-background-color: #F8FBFF; -fx-border-radius: 8; -fx-background-radius: 8;";

    private final EventController controller;

    public EventDetailsView(EventController controller) {
        this.controller = controller;
    }

    public Parent getView() {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(16));
        root.setStyle("-fx-background-color: #F8FAFC;");

        VBox top = new VBox(new NavigationBar(controller.getSceneManager(), controller.getUserSession()),
                backButton());
        root.setTop(top);

        EventData event = controller.getSelectedEvent();
        if (event == null) {
            Label missing = new Label("Event not found.");
            missing.setStyle("-fx-font-size: 15px; -fx-text-fill: #B91C1C; -fx-padding: 24 0 0 0;");
            root.setCenter(missing);
            return root;
        }

        boolean organizerView = controller.getUserSession().hasRole(Role.EVENT_ORGANIZER);
        ScrollPane scrollPane = new ScrollPane(content(event, organizerView));
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        root.setCenter(scrollPane);
        return root;
    }

    private Button backButton() {
        Button backBtn = new Button("← Back");
        backBtn.setStyle(GHOST_BTN);
        backBtn.setOnMouseEntered(e -> backBtn.setStyle(GHOST_BTN_HOVER));
        backBtn.setOnMouseExited(e -> backBtn.setStyle(GHOST_BTN));
        backBtn.setOnAction(e -> controller.goBackFromDetails());
        return backBtn;
    }

    private VBox content(EventData event, boolean organizerView) {
        VBox content = new VBox(10);
        content.setPadding(new Insets(16, 0, 0, 0));

        Label title = new Label(event.getTitle());
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");
        title.setWrapText(true);

        String status = event.getStatusBadge();
        Label badge = new Label("Status: " + status);
        badge.setStyle(badgeStyle(status));

        TextFlow category = meta("Category", titleCase(event.getCategory().name()));
        TextFlow organizer = meta("Organizer", event.getOrganizerName());
        TextFlow schedule = meta("Schedule", scheduleText(event));
        TextFlow venue = meta("Venue", event.getVenueName() + "  ·  " + event.getVenueAddress()
                + "  ·  Capacity " + event.getCapacity());

        Label descTitle = new Label("Description");
        descTitle.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");
        Label desc = new Label(event.getDescription());
        desc.setWrapText(true);
        desc.setStyle("-fx-text-fill: #334155; -fx-font-size: 13px;");

        Label tiersTitle = new Label("Ticket Tiers");
        tiersTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");

        content.getChildren().addAll(title, badge, category, organizer, schedule, venue);
        if (!organizerView) {
            SaveControls saveControls = saveControls(event);
            content.getChildren().addAll(saveControls.button(), saveControls.message());
        }
        content.getChildren().addAll(descTitle, desc, tiersTitle, tiersSection(event, organizerView));
        return content;
    }

    private String scheduleText(EventData event) {
        if (event.getStartDateTime().toLocalDate().equals(event.getEndDateTime().toLocalDate())) {
            return event.getStartDateTime().format(DATE_FMT) + "  ·  "
                    + event.getStartDateTime().format(TIME_FMT) + " – " + event.getEndDateTime().format(TIME_FMT);
        }
        return event.getStartDateTime().format(DATE_FMT) + "  –  " + event.getEndDateTime().format(DATE_FMT);
    }

    private SaveControls saveControls(EventData event) {
        boolean isSaved = controller.isEventSaved(event.getId());
        Button saveBtn = new Button(isSaved ? "Saved ✓" : "Save to Itinerary");
        saveBtn.setStyle(isSaved ? SAVED_BTN : PRIMARY_BTN);
        saveBtn.setTooltip(new Tooltip("Save or remove this event from your itinerary"));
        Label saveMessage = new Label();
        saveMessage.setWrapText(true);
        saveBtn.setOnMouseEntered(e -> saveBtn.setStyle(
                controller.isEventSaved(event.getId()) ? SAVED_BTN_HOVER : PRIMARY_BTN_HOVER));
        saveBtn.setOnMouseExited(e -> saveBtn.setStyle(
                controller.isEventSaved(event.getId()) ? SAVED_BTN : PRIMARY_BTN));
        saveBtn.setOnAction(e -> {
            try {
                boolean nowSaved = controller.toggleSaveEvent(event.getId());
                saveBtn.setText(nowSaved ? "Saved ✓" : "Save to Itinerary");
                saveBtn.setStyle(nowSaved ? SAVED_BTN : PRIMARY_BTN);
                saveMessage.setText(nowSaved
                        ? "Added to your Itinerary."
                        : "Removed from your Itinerary.");
            } catch (RuntimeException error) {
                saveMessage.setText(error.getMessage());
            }
        });
        return new SaveControls(saveBtn, saveMessage);
    }

    private VBox tiersSection(EventData event, boolean organizerView) {
        VBox tiersBox = new VBox(8);
        for (TierData tier : event.getTicketTiers()) {
            tiersBox.getChildren().add(tierRow(event, tier, organizerView));
        }
        if (event.getTicketTiers().isEmpty()) {
            Label noTiers = new Label("No ticket tiers available for this event.");
            noTiers.setStyle("-fx-text-fill: #64748B; -fx-font-size: 13px;");
            tiersBox.getChildren().add(noTiers);
        }
        return tiersBox;
    }

    private HBox tierRow(EventData event, TierData tier, boolean organizerView) {
        String priceText = tier.getPrice().compareTo(BigDecimal.ZERO) == 0
                ? "Free"
                : "EGP " + tier.getPrice().toPlainString();
        Label tierInfo = new Label(tier.getName() + "  ·  " + priceText
                + "  ·  " + tier.getAvailableQuantity() + " of " + tier.getTotalQuantity() + " left");
        tierInfo.setStyle("-fx-text-fill: #334155; -fx-font-size: 14px;");
        tierInfo.setWrapText(true);
        tierInfo.setAccessibleText(tier.getName() + ", " + priceText);

        HBox row = organizerView
                ? new HBox(12, tierInfo)
                : new HBox(12, tierInfo, bookButton(event, tier));
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(10));
        row.setStyle(TIER_ROW);
        row.setOnMouseEntered(e -> row.setStyle(TIER_ROW_HOVER));
        row.setOnMouseExited(e -> row.setStyle(TIER_ROW));
        return row;
    }

    private Button bookButton(EventData event, TierData tier) {
        boolean soldOut = tier.getAvailableQuantity() <= 0;
        Button bookBtn = new Button(soldOut ? "Sold Out" : "Select & Book");
        bookBtn.setDisable(soldOut);
        bookBtn.setOpacity(soldOut ? 0.55 : 1);
        bookBtn.setStyle(PRIMARY_BTN);
        bookBtn.setAccessibleText("Book " + tier.getName() + " for " + event.getTitle());
        bookBtn.setOnMouseEntered(e -> bookBtn.setStyle(PRIMARY_BTN_HOVER));
        bookBtn.setOnMouseExited(e -> bookBtn.setStyle(PRIMARY_BTN));
        bookBtn.setOnAction(e -> controller.goToCheckout(event.getId(), tier.getId()));
        return bookBtn;
    }

    private TextFlow meta(String key, String value) {
        Text label = new Text(key + ":  ");
        label.setStyle("-fx-font-weight: bold; -fx-fill: #0F172A; -fx-font-size: 13px;");
        Text detail = new Text(value);
        detail.setStyle("-fx-fill: #475569; -fx-font-size: 13px;");
        return new TextFlow(label, detail);
    }

    private String titleCase(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        return value.charAt(0) + value.substring(1).toLowerCase();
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

    private record SaveControls(Button button, Label message) {
    }
}
