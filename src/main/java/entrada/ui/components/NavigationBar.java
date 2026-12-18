package entrada.ui.components;

import entrada.enums.Role;
import entrada.navigation.Page;
import entrada.navigation.SceneManager;
import entrada.session.UserSession;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

import java.util.Objects;

public class NavigationBar extends HBox {
    private final SceneManager sceneManager;
    private final UserSession userSession;

    public NavigationBar(SceneManager sceneManager, UserSession userSession) {
        this.sceneManager = Objects.requireNonNull(sceneManager, "Scene manager is required");
        this.userSession = Objects.requireNonNull(userSession, "User session is required");
        setSpacing(8);
        setPadding(new Insets(12));
        setAlignment(Pos.CENTER_LEFT);
        setStyle("-fx-background-color: white;");

        Label title = new Label("ENTRADA");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        getChildren().add(title);
        getChildren().add(createNavigationButton("Home", Page.HOME));

        if (userSession.hasRole(Role.ATTENDEE) || userSession.hasRole(Role.SYSTEM_ADMINISTRATOR)) {
            getChildren().add(createNavigationButton("Dashboard", dashboardPage()));
        }
        if (userSession.hasRole(Role.ATTENDEE)) {
            getChildren().add(createNavigationButton("Explore Events", Page.EXPLORE_EVENTS));
            getChildren().add(createNavigationButton("Saved Events", Page.SAVED_EVENTS));
            getChildren().add(createNavigationButton("Itinerary", Page.ITINERARY));
            getChildren().add(createNavigationButton("Profile", Page.PROFILE));
        }
        if (userSession.hasRole(Role.SYSTEM_ADMINISTRATOR)) {
            getChildren().add(createNavigationButton("Manage Users", Page.MANAGE_USERS));
            getChildren().add(createNavigationButton("Manage Venues", Page.MANAGE_VENUES));
        }

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        getChildren().add(spacer);
        getChildren().add(createLogoutButton());
    }

    private Page dashboardPage() {
        return userSession.hasRole(Role.ATTENDEE) ? Page.ATTENDEE_DASHBOARD : Page.ADMIN_DASHBOARD;
    }

    private Button createNavigationButton(String text, Page page) {
        Button button = new Button(text);
        boolean available = sceneManager.isPageRegistered(page) && sceneManager.canNavigateTo(page);
        button.setDisable(!available);
        if (!available) button.setTooltip(new Tooltip("This page is not available yet."));
        button.setOnAction(event -> safelyShow(page));
        return button;
    }

    private Button createLogoutButton() {
        Button logout = new Button("Logout");
        logout.setDisable(!userSession.isAuthenticated());
        logout.setOnAction(event -> {
            userSession.logout();
            safelyShow(Page.LOGIN);
        });
        return logout;
    }

    private void safelyShow(Page page) {
        if (sceneManager.isPageRegistered(page) && sceneManager.canNavigateTo(page)) {
            sceneManager.showPage(page);
        }
    }
}
