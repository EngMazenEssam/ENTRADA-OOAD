package entrada;

import entrada.database.DatabaseInitializer;
import entrada.navigation.Page;
import entrada.navigation.SceneManager;
import entrada.repository.UserRepository;
import entrada.session.UserSession;
import entrada.ui.attendee.ProfilePage;
import entrada.ui.auth.LoginPage;
import entrada.ui.auth.RegisterPage;
import javafx.application.Application;
import javafx.stage.Stage;

import java.io.IOException;

public class Main extends Application {

    @Override
    public void start(Stage stage) {
        stage.setTitle("ENTRADA");
        SceneManager sceneManager = new SceneManager(stage, new UserSession());
        stage.setMinWidth(360);
        stage.setWidth(1100);
        stage.setHeight(740);
        sceneManager.registerPage(Page.LOGIN, () -> new LoginPage(sceneManager));
        sceneManager.registerPage(Page.REGISTER, () -> new RegisterPage(sceneManager));
        sceneManager.registerPage(Page.PROFILE, () -> new ProfilePage(sceneManager));
        sceneManager.showPage(Page.LOGIN);
    }

    public static void main(String[] args) throws IOException {
        DatabaseInitializer.initialize(UserRepository.USERS_FILE);
        launch(args);
    }
}
