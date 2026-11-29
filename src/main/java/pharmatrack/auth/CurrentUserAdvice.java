package pharmatrack.auth;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class CurrentUserAdvice {

    private final AccessPolicy accessPolicy;

    public CurrentUserAdvice(AccessPolicy accessPolicy) {
        this.accessPolicy = accessPolicy;
    }

    @ModelAttribute
    public void addCurrentUser(HttpServletRequest request, Model model) {
        SessionUser user = SessionUser.from(request.getSession(false));
        if (user != null) {
            model.addAttribute("currentUser", user);
            model.addAttribute("allowedPages", accessPolicy.allowedPages(user.role()));
        }
    }
}