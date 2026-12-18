package entrada.ui.home;

import entrada.controller.home.HomeController;
import entrada.model.event.Event;
import entrada.model.event.TicketTier;
import entrada.navigation.Page;
import entrada.session.UserSession;
import entrada.ui.components.NavigationBar;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

public class HomePage {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM uuuu, HH:mm");
    private final HomeController controller;

    public HomePage(HomeController controller) {
        this.controller = Objects.requireNonNull(controller, "Home controller is required");
    }

    public Parent getView() {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #f2f2f2;");
        UserSession session = controller.getUserSession();
        root.setTop(new NavigationBar(controller.getSceneManager(), session));

        VBox content = new VBox(18);
        content.setPadding(new Insets(24));

        Label welcome = new Label("Welcome, " + controller.getWelcomeName());
        welcome.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");
        Label introduction = new Label("Discover events, save favourites, and manage your ENTRADA experience.");
        VBox welcomeSection = whiteSection(welcome, introduction);

        content.getChildren().addAll(welcomeSection,
                eventSection("Featured Events", controller.getFeaturedEvents()),
                eventSection("Upcoming Events", controller.getUpcomingEvents()), categorySection());

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: #f2f2f2; -fx-background-color: #f2f2f2;");
        root.setCenter(scrollPane);
        return root;
    }

    private VBox eventSection(String heading, List<Event> events) {
        Label title = heading(heading);
        VBox section = whiteSection(title);
        if (events.isEmpty()) {
            section.getChildren().add(new Label("No events are available yet."));
        } else {
            FlowPane cards = new FlowPane(12, 12);
            cards.setPrefWrapLength(900);
            for (Event event : events) cards.getChildren().add(eventCard(event));
            section.getChildren().add(cards);
        }
        return section;
    }

    private VBox categorySection() {
        VBox section = whiteSection(heading("Event Categories"));
        FlowPane categories = new FlowPane(10, 10);
        categories.setPrefWrapLength(900);
        for (entrada.enums.EventCategory category : entrada.enums.EventCategory.values()) {
            Label label = new Label(category.name().replace('_', ' '));
            label.setStyle("-fx-background-color: #e8e8e8; -fx-padding: 8 12 8 12;");
            categories.getChildren().add(label);
        }
        section.getChildren().add(categories);
        return section;
    }

    private VBox eventCard(Event event) {
        VBox card = new VBox(6);
        card.setPadding(new Insets(12));
        card.setPrefWidth(250);
        card.setStyle("-fx-border-color: #d9d9d9; -fx-background-color: white;");
        Label name = new Label(event.getTitle());
        name.setWrapText(true);
        name.setStyle("-fx-font-weight: bold;");
        card.getChildren().addAll(name,
                new Label("Category: " + event.getCategory()),
                new Label("Date: " + event.getStartDateTime().format(DATE_FORMAT)),
                new Label("Venue: " + event.getVenue().getName()),
                new Label("Status: " + event.getStatus()),
                new Label("From: " + priceText(event)));

        Button details = new Button("View Details");
        details.setDisable(true);
        details.setTooltip(new javafx.scene.control.Tooltip(
                "Event details navigation will be enabled when selected-event navigation is available."));
        card.getChildren().add(details);

        if (controller.canNavigateTo(Page.EXPLORE_EVENTS)) {
            Button explore = new Button("Explore Events");
            explore.setOnAction(action -> controller.navigateTo(Page.EXPLORE_EVENTS));
            card.getChildren().add(explore);
        }
        return card;
    }

    private String priceText(Event event) {
        return event.getTicketTiers().stream().map(TicketTier::getPrice).min(BigDecimal::compareTo)
                .map(this::formatPrice).orElse("Price unavailable");
    }

    private String formatPrice(BigDecimal price) {
        return price.signum() == 0 ? "Free" : price.toPlainString();
    }

    private VBox whiteSection(javafx.scene.Node... children) {
        VBox section = new VBox(10, children);
        section.setPadding(new Insets(16));
        section.setStyle("-fx-background-color: white;");
        VBox.setVgrow(section, Priority.NEVER);
        return section;
    }

    private Label heading(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        return label;
    }
}
