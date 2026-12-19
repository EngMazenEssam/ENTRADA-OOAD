package entrada.ui.organizer;

import entrada.controller.organizer.OrganizerEventController;
import entrada.navigation.SceneManager;
import entrada.repository.EventRepository.EventData;
import entrada.session.UserSession;
import entrada.ui.components.NavigationBar;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Function;

public class ManageEventsView extends ScrollPane {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM uuuu, HH:mm");
    private final OrganizerEventController controller;
    private final SceneManager sceneManager;
    private final UserSession session;
    private final Label message = new Label();

    public ManageEventsView(OrganizerEventController controller, SceneManager sceneManager, UserSession session) {
        this.controller = controller;
        this.sceneManager = sceneManager;
        this.session = session;
        setContent(buildRoot());
        setFitToWidth(true);
        setStyle("-fx-background: #f2f2f2; -fx-background-color: #f2f2f2;");
    }

    public Parent getView() {
        return this;
    }

    private BorderPane buildRoot() {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #f2f2f2;");
        root.setTop(new NavigationBar(sceneManager, session));
        root.setCenter(controller.isOrganizerSession()
                ? manageContent() : new Label("Organizer login is required to manage events."));
        return root;
    }

    private VBox manageContent() {
        Label heading = new Label("Manage Events");
        heading.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");
        Button create = new Button("Create New Event");
        create.setOnAction(event -> controller.openCreateEvent());
        HBox header = new HBox(12, heading, create);
        header.setAlignment(Pos.CENTER_LEFT);

        message.setWrapText(true);
        VBox content = new VBox(14, header, message, eventsTable());
        content.setPadding(new Insets(24));
        return content;
    }

    private TableView<EventData> eventsTable() {
        TableView<EventData> table = new TableView<>();
        table.setPlaceholder(new Label("You have not created any events yet. Use Create New Event to add one."));
        table.setPrefHeight(430);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<EventData, String> title = textColumn("Event", EventData::getTitle, 220);
        TableColumn<EventData, String> date = textColumn("Date", this::formatDate, 160);
        TableColumn<EventData, String> venue = textColumn("Venue", EventData::getVenueName, 160);
        TableColumn<EventData, String> status = textColumn("Status",
                row -> row.getStatus() == null ? "" : row.getStatus().name(), 110);

        table.getColumns().addAll(List.of(title, date, venue, status, actionsColumn()));
        table.setItems(FXCollections.observableArrayList(controller.getManagedEvents()));
        return table;
    }

    private TableColumn<EventData, String> textColumn(String title, Function<EventData, String> value, double width) {
        TableColumn<EventData, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new SimpleStringProperty(value.apply(cell.getValue())));
        column.setPrefWidth(width);
        return column;
    }

    private TableColumn<EventData, Void> actionsColumn() {
        TableColumn<EventData, Void> actions = new TableColumn<>("Actions");
        actions.setPrefWidth(120);
        actions.setCellFactory(column -> editCell());
        return actions;
    }

    private TableCell<EventData, Void> editCell() {
        Button edit = new Button("Edit");
        TableCell<EventData, Void> cell = new TableCell<>() {
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : edit);
            }
        };
        edit.setOnAction(event -> editRow(cell));
        return cell;
    }

    private void editRow(TableCell<EventData, Void> cell) {
        try {
            controller.prepareEdit(cell.getTableView().getItems().get(cell.getIndex()).getId());
        } catch (IllegalArgumentException | IllegalStateException exception) {
            message.setText(exception.getMessage());
        }
    }

    private String formatDate(EventData event) {
        return event.getStartDateTime() == null ? "" : event.getStartDateTime().format(DATE_FORMAT);
    }
}
