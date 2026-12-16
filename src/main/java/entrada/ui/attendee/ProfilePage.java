package entrada.ui.attendee;

import entrada.controller.attendee.ProfileController;
import entrada.model.user.User;
import entrada.navigation.SceneManager;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class ProfilePage extends ScrollPane {
    public ProfilePage(SceneManager scenes) {
        ProfileController controller = new ProfileController(scenes);
        User user = controller.currentUser();
        if (user == null) {
            setContent(new Label("Sign in as an attendee to view your profile."));
            return;
        }

        getStylesheets().add(ProfilePage.class.getResource("/profile.css").toExternalForm());
        getStyleClass().add("profile");
        setFitToWidth(true);

        Label brand = new Label("ENTRADA");
        brand.getStyleClass().add("brand");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button logout = new Button("Logout");
        logout.setOnAction(event -> controller.logout());
        HBox header = new HBox(12, brand, spacer, logout);
        header.setAlignment(Pos.CENTER_LEFT);

        Label fullName = new Label(user.getFullName());
        fullName.getStyleClass().add("name");
        Label address = new Label(user.getEmail());
        String joined = user.getCreatedAt().format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH));
        VBox banner = new VBox(5, fullName, address, new Label("Member since " + joined));
        banner.getStyleClass().add("banner");

        TextField name = new TextField(user.getFullName());
        TextField email = new TextField(user.getEmail());
        name.setEditable(false);
        email.setEditable(false);
        Label feedback = new Label();
        feedback.setWrapText(true);
        Button edit = new Button("Edit Profile");
        edit.getStyleClass().add("primary");
        edit.setOnAction(event -> {
            if (!name.isEditable()) {
                name.setEditable(true);
                email.setEditable(true);
                edit.setText("Save Changes");
                feedback.setText("");
                name.requestFocus();
                return;
            }

            String error = controller.save(name.getText(), email.getText());
            if (!error.isEmpty()) {
                feedback.setText(error);
                return;
            }
            name.setText(user.getFullName());
            email.setText(user.getEmail());
            fullName.setText(user.getFullName());
            address.setText(user.getEmail());
            name.setEditable(false);
            email.setEditable(false);
            edit.setText("Edit Profile");
            feedback.setText("Profile saved.");
        });
        Label personalTitle = new Label("Personal Details");
        personalTitle.getStyleClass().add("heading");
        VBox details = new VBox(12, personalTitle, field("Full Name", name),
                field("Email Address", email), edit, feedback);
        details.getStyleClass().add("card");

        PasswordField current = new PasswordField();
        PasswordField password = new PasswordField();
        PasswordField confirmation = new PasswordField();
        Label result = new Label();
        result.setWrapText(true);
        Button update = new Button("Update Password");
        update.getStyleClass().add("primary");
        update.setOnAction(event -> {
            result.setText(controller.changePassword(current.getText(), password.getText(), confirmation.getText()));
            current.clear();
            password.clear();
            confirmation.clear();
        });
        Label passwordTitle = new Label("Change Password");
        passwordTitle.getStyleClass().add("heading");
        VBox security = new VBox(12, passwordTitle, field("Current Password", current),
                field("New Password", password), field("Confirm New Password", confirmation), update, result);
        security.getStyleClass().add("card");

        VBox content = new VBox(16, header, banner, details, security);
        content.setMaxWidth(820);
        content.getStyleClass().add("content-box");
        setContent(new StackPane(content));
    }

    private VBox field(String caption, TextField input) {
        Label label = new Label(caption);
        label.setLabelFor(input);
        return new VBox(5, label, input);
    }
}
