package entrada;

import entrada.database.DatabaseInitializer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

public class Main extends Application {

    @Override
    public void start(Stage stage) {
        Label message = new Label("ENTRADA is ready to grow.");
        Scene scene = new Scene(new StackPane(message), 480, 240);

        stage.setTitle("ENTRADA");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        DatabaseInitializer.initialize();
        launch(args);
    }
}
