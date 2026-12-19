package entrada.ui.attendee;

import entrada.controller.attendee.ProfileController;
import entrada.model.user.User;
import entrada.navigation.Page;
import entrada.navigation.SceneManager;
import entrada.ui.components.NavigationBar;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

public class ProfilePage extends ScrollPane {
    private final ProfileController controller;

    public ProfilePage(SceneManager scenes) {
        controller = new ProfileController(scenes);
        User user = controller.currentUser();
        Button logout = new Button("Logout");
        logout.setOnAction(event -> controller.logout());

        VBox content = new VBox(12);
        content.setPadding(new Insets(16));
        content.setAlignment(Pos.TOP_CENTER);
        content.setStyle("-fx-background-color: #f2f2f2;");
        if (user == null) {
            content.getChildren().add(new Label("Sign in as an attendee to view your profile."));
        } else {
            Button explore = new Button("Explore Events");
            explore.setOnAction(event -> scenes.showPage(Page.EXPLORE_EVENTS));
            content.getChildren().addAll(personalInformation(user), changePassword(), explore);
        }
        content.getChildren().add(logout);
        setFitToWidth(true);
        setFitToHeight(true);
        setContent(new VBox(new NavigationBar(scenes, scenes.getUserSession()), content));
    }

    private VBox personalInformation(User user) {
        TextField name = new TextField(user.getFullName());
        TextField email = new TextField(user.getEmail());
        Label role = new Label("Role: " + user.getRole());
        Label message = new Label();
        message.setWrapText(true);
        Button save = new Button("Save Changes");
        save.setOnAction(event -> {
            String error = controller.save(name.getText(), email.getText());
            if (!error.isEmpty()) {
                message.setText(error);
                return;
            }
            name.setText(user.getFullName());
            email.setText(user.getEmail());
            message.setText("Profile saved.");
        });

        VBox section = section("Personal Information");
        section.getChildren().addAll(new Label("Full name"), name, new Label("Email"), email,
                role, save, message);
        return section;
    }

    private VBox changePassword() {
        PasswordField current = new PasswordField();
        PasswordField password = new PasswordField();
        PasswordField confirmation = new PasswordField();
        Label message = new Label();
        message.setWrapText(true);
        Button change = new Button("Change Password");
        change.setOnAction(event -> {
            String error = controller.changePassword(current.getText(), password.getText(), confirmation.getText());
            if (!error.isEmpty()) {
                message.setText(error);
                return;
            }
            current.clear();
            password.clear();
            confirmation.clear();
            message.setText("Password updated.");
        });

        VBox section = section("Change Password");
        section.getChildren().addAll(new Label("Current password"), current,
                new Label("New password"), password, new Label("Confirm new password"), confirmation,
                change, message);
        return section;
    }

    private VBox section(String title) {
        VBox section = new VBox(6, new Label(title), new Separator());
        section.setMaxWidth(420);
        section.setPadding(new Insets(14));
        section.setStyle("-fx-background-color: white;");
        return section;
    }
}
