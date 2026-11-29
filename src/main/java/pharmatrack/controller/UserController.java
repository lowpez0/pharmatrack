package pharmatrack.controller;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pharmatrack.entity.User;
import pharmatrack.entity.enums.UserRole;
import pharmatrack.service.UserService;

@Controller
@RequestMapping("/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    // Only these fields can be filled from the add-user form.
    // Without this, a crafted request could send userId and overwrite an existing account.
    @InitBinder("newUser")
    public void allowAddUserFields(WebDataBinder binder) {
        binder.setAllowedFields("username", "password", "fullName", "role");
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("users", userService.getAllUsers());
        model.addAttribute("roles", UserRole.values());

        // After a failed save, "newUser" already holds what was typed
        if (!model.containsAttribute("newUser")) {
            model.addAttribute("newUser", new User());
        }
        return "admin/users/users";
    }

    @PostMapping("/save")
    public String save(@ModelAttribute("newUser") User user, RedirectAttributes redirect) {
        try {
            userService.createUser(user);
            redirect.addFlashAttribute("successMessage", "User account created.");
        } catch (IllegalArgumentException ex) {
            reopenDialog(user, ex.getMessage(), redirect);
        } catch (DataIntegrityViolationException ex) {
            reopenDialog(user, "Could not save the account. The username may already be taken.", redirect);
        }
        return "redirect:/users";
    }

    @PostMapping("/{id}/deactivate")
    public String deactivate(@PathVariable int id, RedirectAttributes redirect) {
        userService.deactivateUser(id);
        redirect.addFlashAttribute("successMessage", "Account deactivated.");
        return "redirect:/users";
    }

    @PostMapping("/{id}/activate")
    public String activate(@PathVariable int id, RedirectAttributes redirect) {
        userService.activateUser(id);
        redirect.addFlashAttribute("successMessage", "Account activated.");
        return "redirect:/users";
    }

    private void reopenDialog(User user, String message, RedirectAttributes redirect) {
        user.setPassword(null); // never send the password back to the page
        redirect.addFlashAttribute("newUser", user);
        redirect.addFlashAttribute("dialogError", message);
    }
}