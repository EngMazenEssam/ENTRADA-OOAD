package entrada;

import entrada.controller.attendee.EventController;
import entrada.database.JsonStorage;
import entrada.navigation.Page;
import entrada.navigation.SceneManager;
import entrada.repository.EventRepository;
import entrada.repository.UserRepository;
import entrada.service.EventService;
import entrada.session.UserSession;
import entrada.ui.attendee.AllEventsView;
import entrada.ui.attendee.EventDetailsView;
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
        stage.setMinWidth(360);
        stage.setWidth(1100);
        stage.setHeight(740);

        UserSession session = new UserSession();
        SceneManager sceneManager = new SceneManager(stage, session);
        EventService eventService = new EventService(new EventRepository());
        EventController eventController = new EventController(eventService, sceneManager, session);

        sceneManager.registerPage(Page.LOGIN, () -> new LoginPage(sceneManager));
        sceneManager.registerPage(Page.REGISTER, () -> new RegisterPage(sceneManager));
        sceneManager.registerPage(Page.PROFILE, () -> new ProfilePage(sceneManager));
        sceneManager.registerPage(Page.EXPLORE_EVENTS, () -> new AllEventsView(eventController).getView());
        sceneManager.registerPage(Page.EVENT_DETAILS, () -> new EventDetailsView(eventController).getView());
        sceneManager.showPage(Page.LOGIN);
    }

    public static void main(String[] args) throws IOException {
        new JsonStorage(UserRepository.USERS_FILE).initialize();
        launch(args);
    }
}
