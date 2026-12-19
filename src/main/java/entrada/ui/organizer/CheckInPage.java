package entrada.ui.organizer;

import entrada.controller.organizer.CheckInController;
import entrada.navigation.SceneManager;
import entrada.repository.EventRepository.EventData;
import entrada.session.UserSession;
import entrada.ui.components.NavigationBar;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.time.format.DateTimeFormatter;
import java.util.List;

public class CheckInPage {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM uuuu, HH:mm");
    private final SceneManager sceneManager;
    private final UserSession session;
    private final CheckInController controller;
    private final ComboBox<EventData> eventChoice = new ComboBox<>();
    private final TextField ticketId = new TextField();
    private final Label message = new Label();

    public CheckInPage(CheckInController controller, SceneManager sceneManager, UserSession session) {
        this.controller = controller;
        this.sceneManager = sceneManager;
        this.session = session;
    }

    public Parent getView() {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #f2f2f2;");
        root.setTop(new NavigationBar(sceneManager, session));
        if (!controller.isOrganizerSession()) {
            root.setCenter(new Label("Organizer login is required for ticket check-in."));
            return root;
        }
        root.setCenter(buildContent());
        return root;
    }

    private ScrollPane buildContent() {
        Label heading = new Label("Check-in");
        heading.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");
        Label instructions = new Label("Select one of your events and enter the ticket ID shown on the attendee's ticket.");
        instructions.setWrapText(true);

        List<EventData> events = controller.getOrganizerEvents();
        configureEventChoice(events);
        ticketId.setPromptText("Ticket ID");
        ticketId.setMaxWidth(480);
        Button checkInButton = new Button("Check In Ticket");
        checkInButton.setDefaultButton(true);
        message.setWrapText(true);

        if (events.isEmpty()) {
            message.setText("You have no events to check tickets in for.");
            checkInButton.setDisable(true);
        }
        checkInButton.setOnAction(action -> submitCheckIn());

        VBox form = new VBox(12, heading, instructions, new Label("Event"), eventChoice,
                new Label("Ticket ID"), ticketId, checkInButton, message);
        form.setMaxWidth(560);
        form.setPadding(new Insets(24));
        form.setAlignment(Pos.TOP_LEFT);
        ScrollPane scroll = new ScrollPane(form);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: #f2f2f2; -fx-background-color: #f2f2f2;");
        return scroll;
    }

    private void configureEventChoice(List<EventData> events) {
        eventChoice.getItems().addAll(events);
        eventChoice.setMaxWidth(480);
        eventChoice.setPromptText("Select an event");
        eventChoice.setConverter(new StringConverter<>() {
            @Override
            public String toString(EventData event) {
                return eventLabel(event);
            }

            @Override
            public EventData fromString(String text) {
                return null;
            }
        });
        if (!events.isEmpty()) {
            eventChoice.setValue(events.getFirst());
        }
    }

    private String eventLabel(EventData event) {
        if (event == null) {
            return "";
        }
        String start = event.getStartDateTime() == null ? "" : event.getStartDateTime().format(DATE_FORMAT);
        return event.getTitle() + " — " + start;
    }

    private void submitCheckIn() {
        try {
            EventData selected = eventChoice.getValue();
            message.setText(controller.checkIn(selected == null ? null : selected.getId(), ticketId.getText()));
            ticketId.clear();
        } catch (IllegalArgumentException | IllegalStateException exception) {
            message.setText(exception.getMessage());
        }
    }
}
