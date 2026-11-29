package bg.tuvarna.mechtech.web;

import bg.tuvarna.mechtech.model.AppUser;
import bg.tuvarna.mechtech.model.enums.OrderStatus;
import bg.tuvarna.mechtech.model.enums.Role;
import bg.tuvarna.mechtech.security.CurrentUserService;
import bg.tuvarna.mechtech.service.report.ReportDtos.Period;
import bg.tuvarna.mechtech.service.report.ReportService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;

@Controller
public class HomeController {

    private final ReportService reports;
    private final CurrentUserService currentUser;

    public HomeController(ReportService reports, CurrentUserService currentUser) {
        this.reports = reports;
        this.currentUser = currentUser;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    /** Табло - обобщение за рецепцията/админа; механикът отива директно към своите поръчки. */
    @GetMapping("/")
    public String home(Model model) {
        AppUser user = currentUser.get();
        if (user.getRole() == Role.MECHANIC) {
            return "redirect:/orders/my";
        }
        model.addAttribute("newOrders", reports.countByStatus(OrderStatus.NEW));
        model.addAttribute("inProgress", reports.countByStatus(OrderStatus.ASSIGNED)
                + reports.countByStatus(OrderStatus.IN_PROGRESS));
        model.addAttribute("waitingParts", reports.countByStatus(OrderStatus.WAITING_PARTS));
        model.addAttribute("readyForPickup", reports.countByStatus(OrderStatus.COMPLETED));
        model.addAttribute("overdue", reports.overdueCount());
        model.addAttribute("lowStock", reports.lowStockCount());
        model.addAttribute("revenue30", reports.revenue(Period.of(LocalDate.now().minusDays(30), LocalDate.now())));
        return "index";
    }
}
