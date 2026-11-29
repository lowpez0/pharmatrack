package pharmatrack.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import pharmatrack.auth.AccessPolicy;
import pharmatrack.auth.SessionUser;
import pharmatrack.entity.User;
import pharmatrack.entity.enums.UserRole;
import pharmatrack.service.UserService;

@Controller
public class LoginController {

    private final UserService userService;
    private final AccessPolicy accessPolicy;

    public LoginController(UserService userService, AccessPolicy accessPolicy) {
        this.userService = userService;
        this.accessPolicy = accessPolicy;
    }

    @GetMapping("/")
    public String root() {
        return "redirect:/dashboard"; // the interceptor sends logged-out visitors to /login
    }

    @GetMapping("/login")
    public String loginPage(HttpServletRequest request) {
        SessionUser current = SessionUser.from(request.getSession(false));
        if (current != null) {
            return "redirect:" + accessPolicy.homePath(current.role());
        }
        return "login/login";
    }

    @PostMapping("/login")
    public String login(@RequestParam(required = false) String username,
                        @RequestParam(required = false) String password,
                        @RequestParam(required = false) UserRole role,
                        HttpServletRequest request,
                        Model model) {
        try {
            User user = userService.authenticate(username, password, role);

            // fresh session on every login
            HttpSession old = request.getSession(false);
            if (old != null) old.invalidate();

            request.getSession(true).setAttribute(SessionUser.SESSION_KEY,
                    new SessionUser(user.getUserId(), user.getUsername(), user.getFullName(), user.getRole()));

            return "redirect:" + accessPolicy.homePath(user.getRole());

        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("username", username);
            model.addAttribute("selectedRole", role);
            return "login/login";
        }
    }

    @PostMapping("/logout")
    public String logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
        return "redirect:/login";
    }
}