package entrada.ui.organizer;

import entrada.controller.organizer.CreateEventController;
import entrada.enums.EventCategory;
import entrada.model.event.TicketTier;
import entrada.ui.components.NavigationBar;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public class CreateEventPage extends ScrollPane {
    private final CreateEventController controller;
    private final TextField title = new TextField();
    private final TextArea description = new TextArea();
    private final ComboBox<EventCategory> category = new ComboBox<>();
    private final TextField venue = new TextField();
    private final TextField address = new TextField();
    private final TextField capacity = new TextField();
    private final DatePicker start = new DatePicker();
    private final DatePicker end = new DatePicker();
    private final TextField from = new TextField();
    private final TextField to = new TextField();
    private final TextField name = new TextField();
    private final TextField price = new TextField();
    private final TextField quantity = new TextField();
    private final VBox tiers = new VBox(6);
    private final Label message = new Label();

    public CreateEventPage(CreateEventController controller) {
        this.controller = controller;
        Label heading = new Label("Create Event");
        heading.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");
        description.setPrefRowCount(2);
        description.setWrapText(true);
        category.getItems().addAll(EventCategory.values());
        start.setEditable(false);
        end.setEditable(false);
        from.setPromptText("HH:mm");
        to.setPromptText("HH:mm");
        GridPane fields = new GridPane();
        fields.setHgap(14);
        fields.setVgap(10);
        fields.addRow(0, new Label("Event title"), title);
        fields.addRow(1, new Label("Description"), description);
        fields.addRow(2, new Label("Category"), category);
        fields.addRow(3, new Label("Venue name"), venue);
        fields.addRow(4, new Label("Address"), address);
        fields.addRow(5, new Label("Capacity"), capacity);
        fields.addRow(6, new Label("Starts"), new HBox(8, start, from));
        fields.addRow(7, new Label("Ends"), new HBox(8, end, to));

        name.setPromptText("Tier name");
        price.setPromptText("EGP (0 for free)");
        quantity.setPromptText("Quantity");
        Button add = new Button("Add Ticket Tier");
        add.setOnAction(e -> addTier());
        Button publish = new Button("Publish Event");
        publish.setDefaultButton(true);
        publish.setOnAction(e -> publish());
        Button cancel = new Button("Cancel and log out");
        cancel.setOnAction(e -> controller.logout());
        message.setWrapText(true);
        VBox form = new VBox(12, heading, fields, new Separator(), new Label("Ticket tiers"),
                new HBox(8, name, price, quantity, add), tiers, message, new HBox(10, publish, cancel));
        form.setMaxWidth(690);
        form.setPadding(new Insets(24));
        StackPane container = new StackPane(form);
        container.setAlignment(Pos.TOP_CENTER);
        BorderPane root = new BorderPane();
        root.setTop(new NavigationBar(controller.getSceneManager(),
                controller.getSceneManager().getUserSession()));
        root.setCenter(container);
        setContent(root);
        setFitToWidth(true);
    }

    private void addTier() {
        try {
            TicketTier tier = controller.addTier(name.getText(), price.getText(), quantity.getText());
            Label summary = new Label(tier.getName() + "   |   EGP " + tier.getPrice() + "   |   " + tier.getTotalQuantity() + " tickets");
            Button remove = new Button("Remove");
            HBox row = new HBox(12, summary, remove);
            row.setAlignment(Pos.CENTER_LEFT);
            remove.setOnAction(e -> {
                controller.removeTier(tier);
                tiers.getChildren().remove(row);
            });
            tiers.getChildren().add(row);
            name.clear();
            price.clear();
            quantity.clear();
            message.setText("");
        } catch (IllegalArgumentException e) {
            message.setText(e.getMessage());
        }
    }

    private void publish() {
        if (!name.getText().isBlank() || !price.getText().isBlank() || !quantity.getText().isBlank()) {
            message.setText("Add the unfinished ticket tier or clear its fields.");
            return;
        }
        try {
            controller.publish(title.getText(), description.getText(), category.getValue(),
                    venue.getText(), address.getText(), capacity.getText(),
                    start.getValue(), from.getText(), end.getValue(), to.getText());
            message.setText("Published " + title.getText() + ". Attendees can now find it in Explore Events.");
            for (TextField field : new TextField[]{title, venue, address, capacity, from, to}) field.clear();
            description.clear();
            category.setValue(null);
            start.setValue(null);
            end.setValue(null);
            tiers.getChildren().clear();
        } catch (IllegalArgumentException | IllegalStateException e) {
            message.setText(e.getMessage());
        }
    }
}
