package entrada;

import entrada.database.DatabaseInitializer;
import entrada.navigation.Page;
import entrada.navigation.SceneManager;
import entrada.session.UserSession;
import javafx.application.Application;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

public class Main extends Application {

    @Override
    public void start(Stage stage) {
        stage.setTitle("ENTRADA");
        SceneManager sceneManager = new SceneManager(stage, new UserSession());
        sceneManager.registerPage(Page.LOGIN,
                () -> new StackPane(new Label("ENTRADA is ready to grow.")));
        sceneManager.showPage(Page.LOGIN);
    }

    public static void main(String[] args) {
        DatabaseInitializer.initialize();
        launch(args);
    }
}
