package pharmatrack.auth;

import jakarta.servlet.http.HttpSession;
import pharmatrack.entity.enums.UserRole;

import java.io.Serializable;

public record SessionUser(int userId, String username, String fullName, UserRole role) implements Serializable {

    public static final String SESSION_KEY = "currentUser";

    public static SessionUser from(HttpSession session) {
        return session == null ? null : (SessionUser) session.getAttribute(SESSION_KEY);
    }
}