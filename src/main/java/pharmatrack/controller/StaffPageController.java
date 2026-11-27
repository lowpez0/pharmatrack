package pharmatrack.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class StaffPageController {
    @GetMapping("/staff/dashboard")
    public String dashboard() {
        return "staff/dashboard/dashboard";
    }

    @GetMapping("/staff/medicines")
    public String medicines() {
        return "staff/medicines/medicines";
    }

    @GetMapping("/staff/inventory")
    public String inventory() {
        return "staff/inventory/inventory";
    }

    @GetMapping("/staff/reports")
    public String reports() {
        return "staff/reports/reports";
    }

    @GetMapping("/staff/profile")
    public String profile() {
        return "staff/profile/profile";
    }
}
