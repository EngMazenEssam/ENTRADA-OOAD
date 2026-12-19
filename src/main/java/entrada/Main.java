package entrada;

import entrada.controller.attendee.EventController;
import entrada.controller.attendee.AttendeeDashboardController;
import entrada.controller.admin.AdminDashboardController;
import entrada.controller.booking.CheckoutController;
import entrada.controller.home.HomeController;
import entrada.controller.organizer.CheckInController;
import entrada.controller.organizer.CreateEventController;
import entrada.controller.organizer.OrganizerDashboardController;
import entrada.controller.organizer.OrganizerEventController;
import entrada.database.JsonStorage;
import entrada.navigation.Page;
import entrada.navigation.SceneManager;
import entrada.repository.EventRepository;
import entrada.repository.UserRepository;
import entrada.service.CheckoutService;
import entrada.service.EventService;
import entrada.service.DashboardService;
import entrada.session.UserSession;
import entrada.ui.attendee.AllEventsView;
import entrada.ui.attendee.EventDetailsView;
import entrada.ui.attendee.ItineraryView;
import entrada.ui.attendee.ProfilePage;
import entrada.ui.attendee.AttendeeDashboardPage;
import entrada.ui.admin.AdminDashboardPage;
import entrada.ui.auth.LoginPage;
import entrada.ui.auth.RegisterPage;
import entrada.ui.booking.CheckoutPage;
import entrada.ui.organizer.CheckInPage;
import entrada.ui.organizer.CreateEventPage;
import entrada.ui.organizer.EditEventPage;
import entrada.ui.organizer.ManageEventsView;
import entrada.ui.organizer.OrganizerDashboardPage;
import entrada.ui.home.HomePage;
import javafx.application.Application;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.List;

public class Main extends Application {

    @Override
    public void start(Stage stage) {
        stage.setTitle("ENTRADA");
        stage.setMinWidth(360);
        stage.setWidth(1100);
        stage.setHeight(740);

        UserSession session = new UserSession();
        SceneManager sceneManager = new SceneManager(stage, session);

        EventRepository repository = new EventRepository();
        EventService eventService = new EventService(repository);

        new CheckoutService(repository).releaseExpired();

        EventController eventController =
                new EventController(eventService, sceneManager, session);

        DashboardService dashboardService = new DashboardService();

        HomeController homeController = new HomeController(
                sceneManager, session, eventService, eventController);

        AttendeeDashboardController attendeeDashboardController =
                new AttendeeDashboardController(
                        session, dashboardService,
                        List.of(), List.of(), List.of());

        AdminDashboardController adminDashboardController =
                new AdminDashboardController(
                        session, dashboardService,
                        List.of(), List.of(), List.of(), List.of());

        OrganizerDashboardController organizerDashboardController =
                new OrganizerDashboardController(session, dashboardService);
        OrganizerEventController organizerEventController =
                new OrganizerEventController(sceneManager, eventService);
        CheckInController checkInController =
                new CheckInController(sceneManager, eventService);

        sceneManager.registerPage(Page.LOGIN,
                () -> new LoginPage(sceneManager));

        sceneManager.registerPage(Page.REGISTER,
                () -> new RegisterPage(sceneManager));

        sceneManager.registerPage(Page.HOME,
                () -> new HomePage(homeController).getView());

        sceneManager.registerPage(Page.ATTENDEE_DASHBOARD,
                () -> new AttendeeDashboardPage(
                        sceneManager, session,
                        attendeeDashboardController).getView());

        sceneManager.registerPage(Page.ADMIN_DASHBOARD,
                () -> new AdminDashboardPage(
                        sceneManager, session,
                        adminDashboardController).getView());

        sceneManager.registerPage(Page.PROFILE,
                () -> new ProfilePage(sceneManager));

        sceneManager.registerPage(Page.EXPLORE_EVENTS,
                () -> new AllEventsView(eventController).getView());

        sceneManager.registerPage(Page.EVENT_DETAILS,
                () -> new EventDetailsView(eventController).getView());

        sceneManager.registerPage(Page.ITINERARY,
                () -> new ItineraryView(eventController).getView());

        sceneManager.registerPage(Page.CREATE_EVENT,
                () -> new CreateEventPage(
                        new CreateEventController(sceneManager, eventService)));

        sceneManager.registerPage(Page.ORGANIZER_DASHBOARD,
                () -> new OrganizerDashboardPage(sceneManager, session, organizerDashboardController).getView());

        sceneManager.registerPage(Page.MANAGE_EVENTS,
                () -> new ManageEventsView(organizerEventController, sceneManager, session).getView());

        sceneManager.registerPage(Page.EDIT_EVENT,
                () -> new EditEventPage(organizerEventController, sceneManager, session).getView());

        sceneManager.registerPage(Page.CHECK_IN,
                () -> new CheckInPage(checkInController, sceneManager, session).getView());

        sceneManager.registerPage(Page.CHECKOUT,
                () -> new CheckoutPage(
                        new CheckoutController(
                                sceneManager, eventController,
                                new CheckoutService(repository))));

        sceneManager.showPage(Page.LOGIN);
    }

    public static void main(String[] args) throws IOException {
        new JsonStorage(UserRepository.USERS_FILE).initialize();
        launch(args);
    }
}
