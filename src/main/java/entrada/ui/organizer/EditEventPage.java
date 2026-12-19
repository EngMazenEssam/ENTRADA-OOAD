package entrada.ui.organizer;

import entrada.controller.organizer.OrganizerEventController;
import entrada.controller.organizer.OrganizerEventController.TierDraft;
import entrada.enums.EventCategory;
import entrada.navigation.SceneManager;
import entrada.repository.EventRepository.EventData;
import entrada.repository.EventRepository.TierData;
import entrada.session.UserSession;
import entrada.ui.components.NavigationBar;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class EditEventPage extends ScrollPane {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
    private final OrganizerEventController controller;
    private final TextField title = new TextField();
    private final TextArea description = new TextArea();
    private final ComboBox<EventCategory> category = new ComboBox<>();
    private final TextField venue = new TextField();
    private final TextField address = new TextField();
    private final TextField capacity = new TextField();
    private final DatePicker start = new DatePicker();
    private final TextField from = new TextField();
    private final DatePicker end = new DatePicker();
    private final TextField to = new TextField();
    private final List<TierFields> tierRows = new ArrayList<>();
    private final VBox tiers = new VBox(6);
    private final Label message = new Label();
    private final Label editingLabel = new Label();

    public EditEventPage(OrganizerEventController controller, SceneManager sceneManager, UserSession session) {
        this.controller = controller;
        BorderPane root = new BorderPane();
        root.setTop(new NavigationBar(sceneManager, session));

        EventData event = controller.getEditingEvent();
        if (event == null) {
            root.setCenter(emptyContent());
        } else {
            configureInputs();
            populateFields(event);
            root.setCenter(formContent());
        }
        setContent(root);
        setFitToWidth(true);
    }

    public Parent getView() {
        return this;
    }

    private VBox emptyContent() {
        VBox empty = new VBox(12, new Label("Select an event to edit from Manage Events."));
        Button back = new Button("Back to Manage Events");
        back.setOnAction(action -> controller.cancelEdit());
        empty.getChildren().add(back);
        empty.setPadding(new Insets(24));
        return empty;
    }

    private void configureInputs() {
        description.setPrefRowCount(2);
        description.setWrapText(true);
        category.getItems().addAll(EventCategory.values());
        start.setEditable(false);
        end.setEditable(false);
        from.setPromptText("HH:mm");
        to.setPromptText("HH:mm");
    }

    private void populateFields(EventData event) {
        editingLabel.setText("Editing: " + event.getTitle());
        title.setText(event.getTitle());
        description.setText(event.getDescription());
        category.setValue(event.getCategory());
        venue.setText(event.getVenueName());
        address.setText(event.getVenueAddress());
        capacity.setText(String.valueOf(event.getCapacity()));
        start.setValue(event.getStartDateTime().toLocalDate());
        from.setText(event.getStartDateTime().toLocalTime().format(TIME_FORMAT));
        end.setValue(event.getEndDateTime().toLocalDate());
        to.setText(event.getEndDateTime().toLocalTime().format(TIME_FORMAT));
        for (TierData tier : event.getTicketTiers()) {
            addTierRow(tier.getId(), tier.getName(), formatPrice(tier.getPrice()),
                    String.valueOf(tier.getTotalQuantity()));
        }
    }

    private String formatPrice(BigDecimal price) {
        return price.compareTo(BigDecimal.ZERO) == 0 ? "0" : price.stripTrailingZeros().toPlainString();
    }

    private StackPane formContent() {
        Label heading = new Label("Edit Event");
        heading.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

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

        Button addTier = new Button("Add Ticket Tier");
        addTier.setOnAction(action -> addTierRow(null, "", "", ""));
        Label tierHint = new Label("Ticket quantities cannot be lower than tickets already sold. Tiers with sold tickets cannot be removed.");
        tierHint.setWrapText(true);
        tierHint.setStyle("-fx-text-fill: #64748B;");
        Button save = new Button("Save Changes");
        save.setDefaultButton(true);
        save.setOnAction(action -> save());
        Button cancel = new Button("Cancel");
        cancel.setOnAction(action -> controller.cancelEdit());
        message.setWrapText(true);

        VBox form = new VBox(12, heading, editingLabel, fields, new Separator(), new Label("Ticket tiers"),
                tierHint, new HBox(8, addTier), tiers, message, new HBox(10, save, cancel));
        form.setMaxWidth(720);
        form.setPadding(new Insets(24));
        StackPane container = new StackPane(form);
        container.setAlignment(Pos.TOP_CENTER);
        container.setPadding(new Insets(12));
        return container;
    }

    private void addTierRow(UUID id, String name, String price, String quantity) {
        TextField tierName = new TextField(name);
        tierName.setPromptText("Tier name");
        TextField tierPrice = new TextField(price);
        tierPrice.setPromptText("EGP (0 for free)");
        TextField tierQuantity = new TextField(quantity);
        tierQuantity.setPromptText("Quantity");
        Button remove = new Button("Remove");
        HBox row = new HBox(8, new Label("Name"), tierName, new Label("Price"), tierPrice,
                new Label("Quantity"), tierQuantity, remove);
        row.setAlignment(Pos.CENTER_LEFT);
        TierFields fields = new TierFields(id, tierName, tierPrice, tierQuantity, row);
        remove.setOnAction(action -> {
            tierRows.remove(fields);
            tiers.getChildren().remove(row);
        });
        tierRows.add(fields);
        tiers.getChildren().add(row);
    }

    private void save() {
        try {
            List<TierDraft> drafts = tierRows.stream().map(this::toDraft).toList();
            controller.saveEdit(title.getText(), description.getText(), category.getValue(),
                    venue.getText(), address.getText(), capacity.getText(),
                    start.getValue(), from.getText(), end.getValue(), to.getText(), drafts);
            message.setText("Event updated successfully.");
            editingLabel.setText("Editing: " + title.getText());
        } catch (IllegalArgumentException | IllegalStateException exception) {
            message.setText(exception.getMessage());
        }
    }

    private TierDraft toDraft(TierFields row) {
        return new TierDraft(row.id(), row.name().getText(), row.price().getText(), row.quantity().getText());
    }

    private record TierFields(UUID id, TextField name, TextField price, TextField quantity, HBox row) {
    }
}
