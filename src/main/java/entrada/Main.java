package entrada;

import entrada.controller.attendee.EventController;
import entrada.database.DatabaseInitializer;
import entrada.model.user.Attendee;
import entrada.navigation.Page;
import entrada.navigation.SceneManager;
import entrada.repository.EventRepository;
import entrada.service.EventService;
import entrada.session.UserSession;
import entrada.ui.attendee.AllEventsView;
import entrada.ui.attendee.EventDetailsView;
import javafx.application.Application;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

public class Main extends Application {

    @Override
    public void start(Stage stage) {
        stage.setTitle("ENTRADA");

        // 1. Setup session and SceneManager
        UserSession userSession = new UserSession();
        SceneManager sceneManager = new SceneManager(stage, userSession);

        // 2. Setup your MVC layers (Repository -> Service -> Controller -> Views)
        EventRepository eventRepository = new EventRepository();
        EventService eventService = new EventService(eventRepository);
        EventController eventController = new EventController(eventService, sceneManager, userSession);

        AllEventsView allEventsView = new AllEventsView(eventController);
        EventDetailsView eventDetailsView = new EventDetailsView(eventController);

        // 3. Register pages in SceneManager
        sceneManager.registerPage(Page.LOGIN,
                () -> new StackPane(new Label("ENTRADA is ready to grow.")));
        sceneManager.registerPage(Page.EXPLORE_EVENTS, allEventsView::getView);
        sceneManager.registerPage(Page.EVENT_DETAILS, eventDetailsView::getView);

        // 4. Temporary Attendee login so you can preview your pages before Auth is merged
        Attendee demoAttendee = new Attendee("Ali Demo", "ali.demo@entrada.com", "hashedPassword123");
        userSession.setCurrentUser(demoAttendee);
        // 5. Open your All Events page
        sceneManager.showPage(Page.EXPLORE_EVENTS);
    }

    public static void main(String[] args) {
        DatabaseInitializer.initialize();
        launch(args);
    }
}