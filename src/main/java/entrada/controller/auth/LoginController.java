package entrada.controller.auth;

import entrada.enums.Role;
import entrada.model.user.User;
import entrada.navigation.Page;
import entrada.navigation.SceneManager;
import entrada.repository.UserRepository;
import entrada.service.AuthService;

import java.io.IOException;

public class LoginController {
    private final SceneManager sceneManager;
    private final AuthService authService;

    public LoginController(SceneManager sceneManager) {
        this(sceneManager, new AuthService(new UserRepository()));
    }

    public LoginController(SceneManager sceneManager, AuthService authService) {
        this.sceneManager = sceneManager;
        this.authService = authService;
    }

    public String login(String email, String password) {
        User user;
        try {
            user = authService.login(email, password);
        } catch (IllegalArgumentException exception) {
            return exception.getMessage();
        } catch (IOException exception) {
            return "Sign in is unavailable. Please try again later.";
        }

        sceneManager.getUserSession().setCurrentUser(user);
        Page dashboard = dashboardFor(user.getRole());
        if ((user.getRole() == Role.ATTENDEE
                || user.getRole() == Role.SYSTEM_ADMINISTRATOR)
                && sceneManager.isPageRegistered(Page.HOME)) {
            dashboard = Page.HOME;
        }
        if (dashboard == Page.ORGANIZER_DASHBOARD && !sceneManager.isPageRegistered(dashboard)) {
            dashboard = Page.CREATE_EVENT;
        }
        if (!sceneManager.isPageRegistered(dashboard)) {
            return "Signed in. Your dashboard is not available yet.";
        }
        sceneManager.showPage(dashboard);
        return "";
    }

    static Page dashboardFor(Role role) {
        return switch (role) {
            case ATTENDEE -> Page.PROFILE;
            case EVENT_ORGANIZER -> Page.ORGANIZER_DASHBOARD;
            case SYSTEM_ADMINISTRATOR -> Page.ADMIN_DASHBOARD;
        };
    }
}
