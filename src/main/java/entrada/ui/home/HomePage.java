package entrada.ui.home;

import entrada.controller.home.HomeController;
import entrada.enums.EventCategory;
import entrada.navigation.Page;
import entrada.repository.EventRepository.EventData;
import entrada.repository.EventRepository.TierData;
import entrada.session.UserSession;
import entrada.ui.components.NavigationBar;
import javafx.geometry.Insets;
import javafx.scene.Node;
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
        content.getChildren().addAll(whiteSection(welcome, new Label(controller.getHomeHint())),
                eventSection(controller.isOrganizer() ? "My Featured Events" : "Featured Events",
                        controller.getFeaturedEvents()),
                eventSection(controller.isOrganizer() ? "My Upcoming Events" : "Upcoming Events",
                        controller.getUpcomingEvents()),
                categorySection());

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: #f2f2f2; -fx-background-color: #f2f2f2;");
        root.setCenter(scrollPane);
        return root;
    }

    private VBox eventSection(String heading, List<EventData> events) {
        VBox section = whiteSection(heading(heading));
        if (events.isEmpty()) {
            section.getChildren().add(new Label(controller.isOrganizer()
                    ? "You have no published upcoming events yet." : "No events are available yet."));
            return section;
        }
        FlowPane cards = new FlowPane(12, 12);
        cards.setPrefWrapLength(900);
        for (EventData event : events) {
            cards.getChildren().add(eventCard(event));
        }
        section.getChildren().add(cards);
        return section;
    }

    private VBox categorySection() {
        VBox section = whiteSection(heading("Event Categories"));
        FlowPane categories = new FlowPane(10, 10);
        for (EventCategory category : EventCategory.values()) {
            Label label = new Label(category.name().replace('_', ' '));
            label.setStyle("-fx-background-color: #e8e8e8; -fx-padding: 8 12 8 12;");
            categories.getChildren().add(label);
        }
        section.getChildren().add(categories);
        return section;
    }

    private VBox eventCard(EventData event) {
        VBox card = new VBox(6);
        card.setPadding(new Insets(12));
        card.setPrefWidth(250);
        card.setStyle("-fx-border-color: #d9d9d9; -fx-background-color: white;");

        Label name = new Label(event.getTitle());
        name.setWrapText(true);
        name.setStyle("-fx-font-weight: bold;");
        card.getChildren().addAll(name, new Label("Category: " + event.getCategory()),
                new Label("Date: " + event.getStartDateTime().format(DATE_FORMAT)),
                new Label("Venue: " + event.getVenueName()),
                new Label("Status: " + event.getStatus()),
                new Label("From: " + priceText(event)));

        Button details = new Button("View Details");
        details.setDisable(!controller.canNavigateTo(Page.EVENT_DETAILS));
        details.setOnAction(action -> controller.openEventDetails(event.getId()));
        card.getChildren().add(details);

        if (controller.isOrganizer() && controller.canNavigateTo(Page.MANAGE_EVENTS)) {
            Button manage = new Button("Manage Events");
            manage.setOnAction(action -> controller.navigateTo(Page.MANAGE_EVENTS));
            card.getChildren().add(manage);
        }
        if (controller.canNavigateTo(Page.EXPLORE_EVENTS)) {
            Button explore = new Button("Explore Events");
            explore.setOnAction(action -> controller.navigateTo(Page.EXPLORE_EVENTS));
            card.getChildren().add(explore);
        }
        return card;
    }

    private String priceText(EventData event) {
        return event.getTicketTiers().stream()
                .map(TierData::getPrice)
                .min(BigDecimal::compareTo)
                .map(this::formatPrice)
                .orElse("Price unavailable");
    }

    private String formatPrice(BigDecimal price) {
        return price.signum() == 0 ? "Free" : price.toPlainString();
    }

    private VBox whiteSection(Node... children) {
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
