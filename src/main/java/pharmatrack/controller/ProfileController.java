package pharmatrack.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pharmatrack.auth.SessionUser;
import pharmatrack.entity.User;
import pharmatrack.service.UserService;

@Controller
@RequestMapping("/profile")
public class ProfileController {

    private final UserService userService;

    public ProfileController(UserService userService) {
        this.userService = userService;
    }

    // AuthInterceptor already redirects logged-out visitors to /login
    @GetMapping
    public String view(@SessionAttribute(SessionUser.SESSION_KEY) SessionUser currentUser,
                       Model model) {
        model.addAttribute("profile", userService.getUserById(currentUser.userId()));
        return "staff/profile/profile";
    }

    // Only these two values are read, so a crafted request can't change the role or ID
    @PostMapping("/update")
    public String update(@SessionAttribute(SessionUser.SESSION_KEY) SessionUser currentUser,
                         @RequestParam("fullName") String fullName,
                         @RequestParam("username") String username,
                         HttpSession session,
                         RedirectAttributes redirect) {
        try {
            User user = userService.updateOwnProfile(currentUser.userId(), fullName, username);

            // Keep the signed-in details in step with the database
            session.setAttribute(SessionUser.SESSION_KEY,
                    new SessionUser(user.getUserId(), user.getUsername(), user.getFullName(), user.getRole()));

            redirect.addFlashAttribute("successMessage", "Profile updated.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("profileError", ex.getMessage());
            redirect.addFlashAttribute("typedFullName", fullName);
            redirect.addFlashAttribute("typedUsername", username);
        }
        return "redirect:/profile";
    }

    // The user ID comes from the session, so people can only change their own password
    @PostMapping("/password")
    public String changePassword(@SessionAttribute(SessionUser.SESSION_KEY) SessionUser currentUser,
                                 @RequestParam("currPass") String currPass,
                                 @RequestParam("newPass") String newPass,
                                 @RequestParam("rePass") String rePass,
                                 RedirectAttributes redirect) {
        try {
            userService.changeOwnPassword(currentUser.userId(), currPass, newPass, rePass);
            redirect.addFlashAttribute("successMessage", "Password changed.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("passwordError", ex.getMessage());
        }
        return "redirect:/profile";
    }
}