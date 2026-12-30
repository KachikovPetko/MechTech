package bg.tuvarna.mechtech.web;

import bg.tuvarna.mechtech.model.AppUser;
import bg.tuvarna.mechtech.model.RepairOrder;
import bg.tuvarna.mechtech.model.enums.OrderStatus;
import bg.tuvarna.mechtech.model.enums.Role;
import bg.tuvarna.mechtech.security.CurrentUserService;
import bg.tuvarna.mechtech.service.MechanicService;
import bg.tuvarna.mechtech.service.OrderService;
import bg.tuvarna.mechtech.service.ProblemLocator;
import bg.tuvarna.mechtech.service.report.ReportDtos.Period;
import bg.tuvarna.mechtech.service.report.ReportService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Controller
public class HomeController {

    private final ReportService reports;
    private final CurrentUserService currentUser;
    private final OrderService orders;
    private final MechanicService mechanics;
    private final ProblemLocator locator;

    public HomeController(ReportService reports, CurrentUserService currentUser, OrderService orders,
                          MechanicService mechanics, ProblemLocator locator) {
        this.reports = reports;
        this.currentUser = currentUser;
        this.orders = orders;
        this.mechanics = mechanics;
        this.locator = locator;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    /** Табло - обобщение за рецепцията/админа; механикът отива директно към своите поръчки. */
    @GetMapping("/")
    public String home(@RequestParam(required = false) Long order, Model model) {
        AppUser user = currentUser.get();
        if (user.getRole() == Role.MECHANIC) {
            return "redirect:/orders/my";
        }
        List<RepairOrder> open = orders.openOrders();
        model.addAttribute("openOrders", open);
        model.addAttribute("mechanics", mechanics.findAllWithWorkload());
        model.addAttribute("byMechanic", open.stream()
                .filter(o -> OrderStatus.active().contains(o.getStatus()))
                .collect(Collectors.groupingBy(o -> o.getMechanic().getId())));
        // показва се избраната поръчка, иначе просрочената или най-спешната
        open.stream().filter(o -> o.getId().equals(order)).findFirst()
                .or(() -> open.stream().filter(o -> !o.getStatus().isFinal())
                        .min(Comparator.comparing((RepairOrder o) -> !o.isOverdue())
                                .thenComparing(o -> -o.getPriority().ordinal()).thenComparing(RepairOrder::getDueDate)))
                .ifPresent(o -> {
                    model.addAttribute("featured", o);
                    model.addAttribute("view", CarView.of(o, locator.locate(o)));
                });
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
