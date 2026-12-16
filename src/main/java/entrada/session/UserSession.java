package entrada.session;

import entrada.enums.AccountStatus;
import entrada.enums.Role;
import entrada.model.user.User;
import entrada.navigation.Page;

import java.util.Objects;

/** Holds the authenticated user for the current application session. */
public class UserSession {
    private User currentUser;

    public void setCurrentUser(User user) {
        this.currentUser = Objects.requireNonNull(user, "User is required");
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public boolean isAuthenticated() {
        return currentUser != null;
    }

    public boolean hasRole(Role role) {
        return isAuthenticated() && currentUser.getRole() == Objects.requireNonNull(role, "Role is required");
    }

    public boolean canAccess(Page page) {
        Objects.requireNonNull(page, "Page is required");
        if (page.isPublicPage()) {
            return true;
        }
        return isAuthenticated()
                && currentUser.getAccountStatus() == AccountStatus.ACTIVE
                && page.isAccessibleBy(currentUser.getRole());
    }

    public void logout() {
        currentUser = null;
    }
}
