package entrada.ui.auth;

import entrada.controller.auth.RegisterController;
import entrada.enums.Role;
import entrada.navigation.Page;
import entrada.navigation.SceneManager;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

public class RegisterPage extends VBox {
    public RegisterPage(SceneManager scenes) {
        RegisterController controller = new RegisterController(scenes);
        TextField name = new TextField();
        TextField email = new TextField();
        PasswordField password = new PasswordField();
        PasswordField confirmation = new PasswordField();
        ComboBox<Role> role = new ComboBox<>();
        role.getItems().addAll(Role.ATTENDEE, Role.EVENT_ORGANIZER);
        role.setValue(Role.ATTENDEE);
        TextField organization = new TextField();
        organization.setDisable(true);
        role.setOnAction(event -> organization.setDisable(role.getValue() != Role.EVENT_ORGANIZER));
        Label message = new Label();
        message.setWrapText(true);

        Button register = new Button("Register");
        register.setDefaultButton(true);
        register.setOnAction(event -> message.setText(controller.register(name.getText(), email.getText(),
                password.getText(), confirmation.getText(), role.getValue(), organization.getText())));
        Button login = new Button("Back to Login");
        login.setOnAction(event -> scenes.showPage(Page.LOGIN));

        VBox form = new VBox(8, new Label("Full name"), name, new Label("Email"), email,
                new Label("Role"), role, new Label("Organization (organizers only)"), organization,
                new Label("Password"), password, new Label("Confirm password"), confirmation,
                register, login, message);
        form.setMaxWidth(300);
        setAlignment(Pos.CENTER);
        getChildren().add(form);
    }
}
