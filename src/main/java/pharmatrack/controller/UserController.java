package pharmatrack.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pharmatrack.entity.User;
import pharmatrack.entity.enums.UserRole;
import pharmatrack.service.UserService;

@Controller
@RequestMapping("/admin/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public String list(Model model) {
        return "admin/users/users";
    }

    @GetMapping("/add")
    public String addForm(Model model) {
        model.addAttribute("user", new User());
        model.addAttribute("roles", UserRole.values());
        return "admin/users/add-user";
    }

    @PostMapping("/save")
    public String save(@ModelAttribute("user") User user, RedirectAttributes redirect) {
        try {
            userService.createUser(user);
            redirect.addFlashAttribute("successMessage", "User account created.");
        } catch (RuntimeException ex) {
            redirect.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/admin/users/add";
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/{id}/deactivate")
    public String deactivate(@PathVariable int id) {
        userService.deactivateUser(id);
        return "redirect:/admin/users";
    }

    @PostMapping("/{id}/activate")
    public String activate(@PathVariable int id) {
        userService.activateUser(id);
        return "redirect:/admin/users";
    }
}
