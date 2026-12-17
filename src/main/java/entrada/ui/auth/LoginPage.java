package entrada.ui.auth;

import entrada.controller.auth.LoginController;
import entrada.navigation.Page;
import entrada.navigation.SceneManager;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

public class LoginPage extends VBox {
    public LoginPage(SceneManager scenes) {
        LoginController controller = new LoginController(scenes);
        TextField email = new TextField();
        PasswordField password = new PasswordField();
        Label message = new Label();
        message.setWrapText(true);

        Button login = new Button("Login");
        login.setDefaultButton(true);
        login.setOnAction(event -> {
            String result = controller.login(email.getText(), password.getText());
            password.clear();
            message.setText(result.isEmpty() ? "Signed in." : result);
        });

        Button register = new Button("Register");
        register.setOnAction(event -> scenes.showPage(Page.REGISTER));
        Button forgot = new Button("Forgot Password?");
        forgot.setOnAction(event -> {
            if (scenes.isPageRegistered(Page.RESET_PASSWORD)) {
                scenes.showPage(Page.RESET_PASSWORD);
            } else {
                message.setText("Password reset is not available yet.");
            }
        });

        VBox form = new VBox(8, new Label("Email"), email, new Label("Password"), password,
                login, register, forgot, message);
        form.setMaxWidth(300);
        setAlignment(Pos.CENTER);
        getChildren().add(form);
    }
}
