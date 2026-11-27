package pharmatrack.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AdminReportsController {
    @GetMapping("/admin/reports")
    public String reports() {
        return "admin/reports/reports";
    }
}
