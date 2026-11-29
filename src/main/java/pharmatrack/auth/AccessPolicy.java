package pharmatrack.auth;

import org.springframework.stereotype.Component;
import pharmatrack.entity.enums.UserRole;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class AccessPolicy {

    private static final Set<UserRole> EVERYONE = EnumSet.allOf(UserRole.class);
    private static final Set<UserRole> ADMIN_ONLY = EnumSet.of(UserRole.ADMIN);

    // Page prefix -> roles allowed. Edit this map to change who can open what.
    private static final Map<String, Set<UserRole>> RULES = Map.of(
            "/dashboard", EVERYONE,
            "/sales", EVERYONE,
            "/medicines", EVERYONE,
            "/orders", ADMIN_ONLY,
            "/reports", ADMIN_ONLY,
            "/users", ADMIN_ONLY
    );

    public boolean canAccess(UserRole role, String path) {
        for (Map.Entry<String, Set<UserRole>> rule : RULES.entrySet()) {
            String prefix = rule.getKey();
            if (path.equals(prefix) || path.startsWith(prefix + "/")) {
                return rule.getValue().contains(role);
            }
        }
        return true; // not a protected page (static files and so on); a login is still required
    }

    public Set<String> allowedPages(UserRole role) {
        return RULES.entrySet().stream()
                .filter(rule -> rule.getValue().contains(role))
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }

    public String homePath(UserRole role) {
        return "/dashboard"; // must be a page every role can open
    }
}