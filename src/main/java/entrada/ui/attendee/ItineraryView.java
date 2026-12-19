package entrada.ui.attendee;

import entrada.controller.attendee.EventController;
import entrada.navigation.Page;
import entrada.repository.EventRepository.EventData;
import entrada.ui.components.NavigationBar;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;
import java.util.List;

public class ItineraryView {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm");
    private final EventController controller;
    private VBox listBox;
    private Label message;

    public ItineraryView(EventController controller) {
        this.controller = controller;
    }

    public Parent getView() {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #F8FAFC;");
        root.setTop(new NavigationBar(controller.getSceneManager(), controller.getUserSession()));

        VBox content = new VBox(14);
        content.setPadding(new Insets(20));

        Label title = new Label("My Itinerary");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");
        Button explore = new Button("Explore Events to Add");
        explore.setOnAction(event -> {
            if (controller.getSceneManager().canNavigateTo(Page.EXPLORE_EVENTS)) {
                controller.getSceneManager().showPage(Page.EXPLORE_EVENTS);
            }
        });
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(10, title, spacer, explore);
        header.setAlignment(Pos.CENTER_LEFT);

        Label help = new Label("Edit your plan with Move Up, Move Down and Remove. "
                + "Any event you save from Event Details is added here automatically.");
        help.setWrapText(true);
        help.setStyle("-fx-text-fill: #475569;");

        message = new Label();
        message.setWrapText(true);
        listBox = new VBox(10);
        content.getChildren().addAll(header, help, message, listBox);

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: #F8FAFC; -fx-background-color: #F8FAFC;");
        root.setCenter(scroll);
        loadItinerary();
        return root;
    }

    private void loadItinerary() {
        loadItinerary(null);
    }

    private void loadItinerary(String status) {
        listBox.getChildren().clear();
        List<EventData> events;
        try {
            events = controller.getSavedEvents();
        } catch (RuntimeException error) {
            message.setText(error.getMessage());
            return;
        }
        if (events.isEmpty()) {
            message.setText(status != null ? status
                    : "Your itinerary is empty. Save events from Explore Events to build your plan.");
            return;
        }
        message.setText(status != null ? status : events.size() + " event(s) in your itinerary.");
        for (int index = 0; index < events.size(); index++) {
            listBox.getChildren().add(row(events.get(index), index, events.size()));
        }
    }

    private HBox row(EventData event, int index, int total) {
        Label order = new Label(String.valueOf(index + 1));
        order.setMinWidth(28);
        order.setAlignment(Pos.CENTER);
        order.setStyle("-fx-font-weight: bold; -fx-font-size: 16px; -fx-text-fill: #2563EB;");

        Label title = new Label(event.getTitle());
        title.setStyle("-fx-font-weight: bold; -fx-text-fill: #0F172A;");
        title.setWrapText(true);
        String date = event.getStartDateTime() == null ? "Date unavailable"
                : event.getStartDateTime().format(DATE_FMT);
        Label info = new Label(date + " | " + event.getVenueName()
                + " | Status: " + controller.getStatusBadge(event));
        info.setWrapText(true);
        info.setStyle("-fx-text-fill: #475569; -fx-font-size: 13px;");
        VBox text = new VBox(4, title, info);
        HBox.setHgrow(text, Priority.ALWAYS);

        Button up = new Button("Move Up");
        up.setDisable(index == 0);
        up.setOnAction(action -> move(event, -1));
        Button down = new Button("Move Down");
        down.setDisable(index == total - 1);
        down.setOnAction(action -> move(event, 1));
        Button details = new Button("Details");
        details.setOnAction(action -> controller.openEventDetailsFrom(event.getId(), Page.ITINERARY));
        Button remove = new Button("Remove");
        remove.setOnAction(action -> remove(event));

        HBox row = new HBox(12, order, text, up, down, details, remove);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(12));
        row.setStyle("-fx-background-color: white; -fx-border-color: #CBD5E1;"
                + " -fx-border-radius: 8; -fx-background-radius: 8;");
        return row;
    }

    private void move(EventData event, int direction) {
        try {
            controller.moveSavedEvent(event.getId(), direction);
            loadItinerary();
        } catch (RuntimeException error) {
            message.setText(error.getMessage());
        }
    }

    private void remove(EventData event) {
        try {
            controller.toggleSaveEvent(event.getId());
            loadItinerary("Removed " + event.getTitle() + " from your itinerary.");
        } catch (RuntimeException error) {
            message.setText(error.getMessage());
        }
    }
}
