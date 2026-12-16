package entrada.controller.auth;

import entrada.enums.Role;
import entrada.navigation.Page;
import entrada.navigation.SceneManager;
import entrada.repository.UserRepository;
import entrada.service.AuthService;

import java.sql.SQLException;

public class RegisterController {
    private final SceneManager sceneManager;
    private final AuthService authService = new AuthService(new UserRepository());

    public RegisterController(SceneManager sceneManager) {
        this.sceneManager = sceneManager;
    }

    public String register(String name, String email, String password, String confirmation,
                           Role role, String organization) {
        try {
            authService.register(name, email, password, confirmation, role, organization);
        } catch (IllegalArgumentException exception) {
            return exception.getMessage();
        } catch (SQLException exception) {
            return "Could not create your account. Please try again later.";
        }
        sceneManager.showPage(Page.LOGIN);
        return "";
    }
}
