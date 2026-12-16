package entrada.controller.attendee;

import entrada.model.user.User;
import entrada.navigation.Page;
import entrada.navigation.SceneManager;
import entrada.repository.UserRepository;
import entrada.service.UserService;

import java.sql.SQLException;

public class ProfileController {
    private final SceneManager scenes;
    private final UserService service;

    public ProfileController(SceneManager scenes) {
        this.scenes = scenes;
        service = new UserService(new UserRepository(), scenes.getUserSession());
    }

    public User currentUser() {
        return scenes.canNavigateTo(Page.PROFILE) ? scenes.getUserSession().getCurrentUser() : null;
    }

    public String save(String name, String email) {
        try {
            service.updateProfile(name, email);
            return "";
        } catch (IllegalArgumentException | IllegalStateException exception) {
            return exception.getMessage();
        } catch (SQLException exception) {
            return "Could not save your details. Please try again.";
        }
    }

    public String changePassword(String current, String password, String confirmation) {
        try {
            service.changePassword(current, password, confirmation);
            return "Password updated.";
        } catch (IllegalArgumentException | IllegalStateException exception) {
            return exception.getMessage();
        } catch (SQLException exception) {
            return "Could not update your password. Please try again.";
        }
    }

    public void logout() {
        scenes.getUserSession().logout();
        scenes.showPage(Page.LOGIN);
    }
}
