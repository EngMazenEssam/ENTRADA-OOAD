package entrada.navigation;

import entrada.session.UserSession;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

/** Navigates registered pages by replacing the root of one primary-stage scene. */
public class SceneManager {
    private final Stage primaryStage;
    private final UserSession userSession;
    private final Map<Page, Supplier<Parent>> pages;

    public SceneManager(Stage primaryStage, UserSession userSession) {
        this.primaryStage = Objects.requireNonNull(primaryStage, "Primary stage is required");
        this.userSession = Objects.requireNonNull(userSession, "User session is required");
        this.pages = new EnumMap<>(Page.class);
    }

    public void registerPage(Page page, Supplier<Parent> pageFactory) {
        pages.put(Objects.requireNonNull(page, "Page is required"),
                Objects.requireNonNull(pageFactory, "Page factory is required"));
    }

    public void showPage(Page page) {
        Objects.requireNonNull(page, "Page is required");
        if (!userSession.canAccess(page)) {
            throw new SecurityException("Current user is not allowed to access " + page);
        }
        Supplier<Parent> pageFactory = pages.get(page);
        if (pageFactory == null) {
            throw new IllegalArgumentException("No view is registered for " + page);
        }

        Parent root = Objects.requireNonNull(pageFactory.get(), "Page factory must return a root node");
        Scene scene = primaryStage.getScene();
        if (scene == null) {
            primaryStage.setScene(new Scene(root, 480, 240));
        } else {
            scene.setRoot(root);
        }
        primaryStage.show();
    }

    public boolean isPageRegistered(Page page) {
        return pages.containsKey(Objects.requireNonNull(page, "Page is required"));
    }

    public boolean canNavigateTo(Page page) {
        return userSession.canAccess(page);
    }

    public Stage getPrimaryStage() {
        return primaryStage;
    }

    public UserSession getUserSession() {
        return userSession;
    }
}
