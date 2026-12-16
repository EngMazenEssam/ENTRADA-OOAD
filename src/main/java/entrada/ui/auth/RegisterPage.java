package entrada.ui.auth;

import entrada.controller.auth.RegisterController;
import entrada.enums.Role;
import entrada.navigation.Page;
import entrada.navigation.SceneManager;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public class RegisterPage extends HBox {
    public RegisterPage(SceneManager sceneManager) {
        getStylesheets().add(RegisterPage.class.getResource("/login.css").toExternalForm());
        getStyleClass().add("login");

        Label location = new Label("PREMIUM CAIRO ACCESS");
        location.getStyleClass().add("location");
        Label headline = new Label("Where Cairo comes alive tonight.");
        headline.getStyleClass().add("headline");
        headline.setWrapText(true);
        Label caption = new Label("Discover concerts and theater, save your favorites and plan your weekend.");
        caption.setWrapText(true);
        VBox overlay = new VBox(16, location, headline, caption);
        overlay.getStyleClass().add("overlay");
        StackPane hero = new StackPane(overlay);
        hero.getStyleClass().add("hero");
        hero.visibleProperty().bind(widthProperty().greaterThanOrEqualTo(840));
        hero.managedProperty().bind(hero.visibleProperty());

        Label star = new Label("\u2605");
        star.getStyleClass().add("star");
        Label brand = new Label("ENTRADA");
        brand.getStyleClass().add("brand");
        HBox logo = new HBox(10, star, new VBox(brand, new Label("TICKETS & PASSES")));
        logo.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("Create Your ENTRADA Account");
        title.getStyleClass().add("title");
        title.setWrapText(true);

        ToggleGroup roles = new ToggleGroup();
        RadioButton attendee = new RadioButton("Attendee");
        RadioButton organizer = new RadioButton("Event Organizer");
        attendee.setToggleGroup(roles);
        organizer.setToggleGroup(roles);
        attendee.setSelected(true);
        FlowPane choices = new FlowPane(16, 6, attendee, organizer);
        TextField name = new TextField();
        TextField email = new TextField();
        TextField organizationName = new TextField();
        PasswordField password = new PasswordField();
        PasswordField confirmation = new PasswordField();
        VBox organization = textField("Organization Name", "Enter your organization name", organizationName);
        organization.visibleProperty().bind(organizer.selectedProperty());
        organization.managedProperty().bind(organizer.selectedProperty());

        RegisterController controller = new RegisterController(sceneManager);
        Label message = new Label();
        message.getStyleClass().add("muted");
        message.setWrapText(true);
        message.setVisible(false);
        message.managedProperty().bind(message.visibleProperty());
        Button register = new Button("Register");
        register.getStyleClass().add("sign-in");
        register.setMaxWidth(Double.MAX_VALUE);
        register.setDefaultButton(true);
        register.setOnAction(event -> {
            Role role = organizer.isSelected() ? Role.EVENT_ORGANIZER : Role.ATTENDEE;
            String error = controller.register(name.getText(), email.getText(), password.getText(),
                    confirmation.getText(), role, organizationName.getText());
            message.setText(error);
            message.setVisible(!error.isEmpty());
            if (error.isEmpty()) {
                password.clear();
                confirmation.clear();
            }
        });

        Hyperlink login = new Hyperlink("Sign In");
        login.setOnAction(event -> sceneManager.showPage(Page.LOGIN));
        HBox account = new HBox(8, new Label("Already have an account?"), login);
        account.getStyleClass().add("account");
        account.setAlignment(Pos.CENTER);

        VBox form = new VBox(12, logo, title, new VBox(6, new Label("Account Type"), choices),
                textField("Full Name", "Enter your full name", name), organization,
                textField("Email Address", "you@example.com", email),
                passwordField("Password", "Create a password", password),
                passwordField("Confirm Password", "Enter your password again", confirmation),
                register, message, account);
        form.setMaxWidth(520);
        form.setAlignment(Pos.CENTER_LEFT);
        form.getStyleClass().add("form");
        ScrollPane panel = new ScrollPane(new StackPane(form));
        panel.setFitToWidth(true);
        panel.setFitToHeight(true);

        hero.setPrefWidth(0);
        panel.setPrefWidth(0);
        hero.setMinWidth(0);
        panel.setMinWidth(0);
        HBox.setHgrow(hero, Priority.ALWAYS);
        HBox.setHgrow(panel, Priority.ALWAYS);
        getChildren().addAll(hero, panel);
    }

    private VBox textField(String name, String prompt, TextField field) {
        Label label = new Label(name);
        field.setPromptText(prompt);
        label.setLabelFor(field);
        return new VBox(6, label, field);
    }

    private VBox passwordField(String name, String prompt, PasswordField hidden) {
        TextField shown = new TextField();
        hidden.setPromptText(prompt);
        shown.setPromptText(prompt);
        shown.textProperty().bindBidirectional(hidden.textProperty());
        shown.setVisible(false);
        hidden.visibleProperty().bind(shown.visibleProperty().not());

        Button toggle = new Button("Show");
        toggle.setOnAction(event -> {
            shown.setVisible(!shown.isVisible());
            toggle.setText(shown.isVisible() ? "Hide" : "Show");
        });
        StackPane fields = new StackPane(hidden, shown);
        HBox.setHgrow(fields, Priority.ALWAYS);
        HBox row = new HBox(fields, toggle);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("password-row");
        return new VBox(6, new Label(name), row);
    }
}
