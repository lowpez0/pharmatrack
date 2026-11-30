package pharmatrack.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.SessionAttribute;
import pharmatrack.auth.SessionUser;
import pharmatrack.entity.enums.UserRole;
import pharmatrack.service.DashboardService;

@Controller
public class DashboardController {

    private final DashboardService dashboardService;

    @Autowired
    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/dashboard")
    public String dashboard(@SessionAttribute(SessionUser.SESSION_KEY) SessionUser currentUser,
                            Model model) {
        model.addAttribute("stock", dashboardService.getStockSummary());

        // Sales figures are only loaded for admins, so they never reach anyone else's page
        if (currentUser.role() == UserRole.ADMIN) {
            model.addAttribute("sales", dashboardService.getSalesSummary());
        }

        return "admin/dashboard/dashboard";
    }
}