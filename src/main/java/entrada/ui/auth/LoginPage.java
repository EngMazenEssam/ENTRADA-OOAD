package entrada.ui.auth;

import entrada.controller.auth.LoginController;
import entrada.navigation.Page;
import entrada.navigation.SceneManager;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public class LoginPage extends HBox {
    private final SceneManager sceneManager;
    private final Label message = new Label();

    public LoginPage(SceneManager sceneManager) {
        this.sceneManager = sceneManager;
        getStylesheets().add(LoginPage.class.getResource("/login.css").toExternalForm());
        getStyleClass().add("login");

        Label headline = new Label("The pulse of Cairo's live entertainment, all in one pass.");
        headline.getStyleClass().add("headline");
        headline.setWrapText(true);
        Label caption = new Label("Discover theater, opera and festivals across Zamalek, New Cairo and the Citadel.");
        caption.setWrapText(true);
        Label location = new Label("LIVE IN CAIRO TONIGHT");
        location.getStyleClass().add("location");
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

        Label title = new Label("Welcome Back to ENTRADA");
        title.getStyleClass().add("title");
        title.setWrapText(true);
        Label intro = new Label("Sign in to manage your bookings, download e-tickets, and discover curated Cairo events.");
        intro.setWrapText(true);
        intro.getStyleClass().add("muted");

        TextField email = new TextField();
        email.setPromptText("you@example.com");
        Label emailLabel = new Label("Email Address");
        emailLabel.setLabelFor(email);

        PasswordField password = new PasswordField();
        TextField visiblePassword = new TextField();
        password.setPromptText("Enter your password");
        visiblePassword.setPromptText(password.getPromptText());
        visiblePassword.textProperty().bindBidirectional(password.textProperty());
        visiblePassword.setVisible(false);
        password.visibleProperty().bind(visiblePassword.visibleProperty().not());
        StackPane fields = new StackPane(password, visiblePassword);
        HBox.setHgrow(fields, Priority.ALWAYS);
        Button toggle = new Button("Show");
        toggle.setOnAction(event -> {
            visiblePassword.setVisible(!visiblePassword.isVisible());
            toggle.setText(visiblePassword.isVisible() ? "Hide" : "Show");
        });
        HBox passwordRow = new HBox(fields, toggle);
        passwordRow.setAlignment(Pos.CENTER_LEFT);
        passwordRow.getStyleClass().add("password-row");

        Hyperlink forgot = new Hyperlink("Forgot Password?");
        forgot.setOnAction(event -> openPage(Page.RESET_PASSWORD));
        HBox links = new HBox(forgot);
        links.setAlignment(Pos.CENTER_RIGHT);

        Button signIn = new Button("Sign In");
        signIn.getStyleClass().add("sign-in");
        signIn.setMaxWidth(Double.MAX_VALUE);
        signIn.setDefaultButton(true);
        LoginController controller = new LoginController(sceneManager);
        Hyperlink profile = new Hyperlink("Open Profile");
        profile.setVisible(false);
        profile.managedProperty().bind(profile.visibleProperty());
        profile.setOnAction(event -> {
            if (sceneManager.canNavigateTo(Page.PROFILE)) {
                openPage(Page.PROFILE);
            } else {
                message.setText("Please sign in again.");
            }
        });
        message.setWrapText(true);
        signIn.setOnAction(event -> {
            var previous = sceneManager.getUserSession().getCurrentUser();
            message.setText(controller.login(email.getText(), password.getText()));
            profile.setVisible(sceneManager.getUserSession().getCurrentUser() != previous
                    && sceneManager.canNavigateTo(Page.PROFILE));
            password.clear();
        });

        Hyperlink register = new Hyperlink("Register");
        register.setOnAction(event -> openPage(Page.REGISTER));
        HBox account = new HBox(8, new Label("Don't have an account?"), register);
        account.getStyleClass().add("account");
        account.setAlignment(Pos.CENTER);

        VBox form = new VBox(18, logo, new VBox(6, title, intro),
                new VBox(6, emailLabel, email),
                new VBox(6, new Label("Password"), passwordRow, links),
                signIn, account, message, profile);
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

    private void openPage(Page page) {
        if (sceneManager.isPageRegistered(page)) {
            sceneManager.showPage(page);
        } else {
            message.setText("This page is not available yet.");
        }
    }
}
