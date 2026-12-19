package entrada.ui.booking;

import entrada.controller.booking.CheckoutController;
import entrada.enums.PaymentMethod;
import entrada.model.user.Attendee;
import entrada.repository.EventRepository.EventData;
import entrada.repository.EventRepository.TierData;
import entrada.ui.components.NavigationBar;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.Duration;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

public class CheckoutPage extends ScrollPane {
    private final CheckoutController controller;
    private final Label stock = new Label();
    private final Label summary = new Label();
    private final Label countdown = new Label("Reserve tickets to hold them for 10 minutes.");
    private final Label message = new Label();
    private final Button reserve = new Button("Reserve Tickets");
    private final Button confirm = new Button("Confirm Booking");
    private final Button back = new Button("Cancel and return");
    private final ComboBox<PaymentMethod> method = new ComboBox<>();
    private final CheckBox decline = new CheckBox("Simulate a declined payment");
    private final Timeline timer = new Timeline(new KeyFrame(Duration.seconds(1), e -> tick()));
    private Instant deadline;

    public CheckoutPage(CheckoutController controller) {
        this.controller = controller;
        Label heading = new Label("Checkout");
        heading.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");
        VBox content = new VBox(14, heading);
        content.setMaxWidth(620);
        content.setPadding(new Insets(24));
        message.setWrapText(true);
        back.setOnAction(e -> back());
        try {
            showOrder(content);
        } catch (IllegalStateException e) {
            message.setText(e.getMessage());
        }
        content.getChildren().addAll(message, back);
        BorderPane root = new BorderPane();
        root.setTop(new NavigationBar(controller.getSceneManager(),
                controller.getSceneManager().getUserSession(), controller::cancel));
        root.setCenter(new StackPane(content));
        setContent(root);
        setFitToWidth(true);
    }

    private void showOrder(VBox content) {
        EventData event = controller.event();
        TierData tier = controller.tier(event);
        Attendee user = controller.attendee();
        String date = event.getStartDateTime().format(DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm"));
        content.getChildren().addAll(new Label(event.getTitle()), new Label(date),
                new Label(event.getVenueName() + " | " + event.getVenueAddress()),
                new Label(user.getFullName() + " | " + user.getEmail()), new Separator(),
                new Label(tier.getName() + " | EGP " + tier.getPrice() + " per ticket"));
        int available = tier.getAvailableQuantity();
        if (available <= 0) throw new IllegalStateException("This tier is sold out.");
        Spinner<Integer> quantity = new Spinner<>(1, available, 1);
        quantity.valueProperty().addListener((obs, old, value) -> updateTotal(tier, value));
        updateTotal(tier, 1);
        stock.setText(available + " available");
        content.getChildren().addAll(new HBox(10, new Label("Quantity"), quantity, stock),
                new Separator(), new Label("Order summary"), summary);
        if (tier.getPrice().signum() > 0) {
            method.getItems().addAll(PaymentMethod.values());
            method.setValue(PaymentMethod.WALLET);
            content.getChildren().addAll(new HBox(10, new Label("Virtual payment"), method), decline);
        } else {
            content.getChildren().add(new Label("Free admission. No payment required."));
        }
        confirm.setDisable(true);
        confirm.setOnAction(e -> confirm());
        timer.setCycleCount(Timeline.INDEFINITE);
        reserve.setOnAction(e -> {
            try {
                deadline = controller.reserve(tier, quantity.getValue());
                stock.setText((available - quantity.getValue()) + " remaining");
                quantity.setDisable(true);
                reserve.setDisable(true);
                confirm.setDisable(false);
                tick();
                timer.play();
                message.setText("Tickets reserved.");
            } catch (IllegalArgumentException | IllegalStateException error) {
                message.setText(error.getMessage());
            }
        });
        content.getChildren().addAll(countdown, new HBox(10, reserve, confirm));
    }

    private void updateTotal(TierData tier, int count) {
        BigDecimal total = tier.getPrice().multiply(BigDecimal.valueOf(count));
        summary.setText(count + " x " + tier.getName() + "   |   Total EGP " + total.toPlainString());
    }

    private void tick() {
        long millis = deadline.toEpochMilli() - Instant.now().toEpochMilli();
        if (millis > 0) {
            long seconds = (millis + 999) / 1000;
            countdown.setText("Time remaining %02d:%02d".formatted(seconds / 60, seconds % 60));
            return;
        }
        confirm.setDisable(true);
        try {
            controller.cancel();
            finish("Reservation expired. Tickets released.");
        } catch (IllegalStateException error) {
            countdown.setText("Expired. Retrying release.");
            message.setText(error.getMessage());
        }
    }

    private void confirm() {
        try {
            UUID id = controller.confirm(method.getValue(), decline.isSelected());
            finish("Booking confirmed. Reference " + id);
        } catch (IllegalStateException | IllegalArgumentException error) {
            if (controller.pending()) message.setText(error.getMessage());
            else finish(error.getMessage());
        }
    }

    private void finish(String result) {
        timer.stop();
        stock.setText("");
        countdown.setText("");
        confirm.setDisable(true);
        method.setDisable(true);
        decline.setDisable(true);
        back.setText("Back to Event Details");
        message.setText(result);
    }

    private void back() {
        try {
            controller.back();
            timer.stop();
        } catch (IllegalStateException error) {
            message.setText(error.getMessage());
        }
    }
}
