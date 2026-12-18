package entrada;

import entrada.controller.admin.AdminDashboardController;
import entrada.controller.attendee.AttendeeDashboardController;
import entrada.controller.home.HomeController;
import entrada.navigation.Page;
import entrada.navigation.SceneManager;
import entrada.service.DashboardService;
import entrada.session.UserSession;
import entrada.ui.admin.AdminDashboardPage;
import entrada.ui.attendee.AttendeeDashboardPage;
import entrada.ui.home.HomePage;
import javafx.application.Application;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.util.List;

public class Main extends Application {

    @Override
    public void start(Stage stage) {
        stage.setTitle("ENTRADA");
        UserSession userSession = new UserSession();
        SceneManager sceneManager = new SceneManager(stage, userSession);

        HomeController homeController = new HomeController(sceneManager, userSession, List.of());
        DashboardService dashboardService = new DashboardService();
        AttendeeDashboardController attendeeDashboardController = new AttendeeDashboardController(
                userSession, dashboardService, List.of(), List.of(), List.of());
        AdminDashboardController adminDashboardController = new AdminDashboardController(
                userSession, dashboardService, List.of(), List.of(), List.of(), List.of());

        sceneManager.registerPage(Page.LOGIN,
                () -> new StackPane(new Label("ENTRADA is ready to grow.")));
        sceneManager.registerPage(Page.HOME, () -> new HomePage(homeController).getView());
        sceneManager.registerPage(Page.ATTENDEE_DASHBOARD,
                () -> new AttendeeDashboardPage(sceneManager, userSession, attendeeDashboardController).getView());
        sceneManager.registerPage(Page.ADMIN_DASHBOARD,
                () -> new AdminDashboardPage(sceneManager, userSession, adminDashboardController).getView());
        sceneManager.showPage(Page.LOGIN);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
