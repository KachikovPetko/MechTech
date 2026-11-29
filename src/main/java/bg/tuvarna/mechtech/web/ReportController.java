package bg.tuvarna.mechtech.web;

import bg.tuvarna.mechtech.model.enums.OrderStatus;
import bg.tuvarna.mechtech.service.CarService;
import bg.tuvarna.mechtech.service.MechanicService;
import bg.tuvarna.mechtech.service.OrderService;
import bg.tuvarna.mechtech.service.dto.OrderFilter;
import bg.tuvarna.mechtech.service.report.ReportDtos.Period;
import bg.tuvarna.mechtech.service.report.ReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;

/** Справки по произволен период - за администратор и рецепционист. */
@Controller
@RequestMapping("/reports")
@PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
public class ReportController {

    private final ReportService reports;
    private final OrderService orderService;
    private final CarService carService;
    private final MechanicService mechanicService;

    public ReportController(ReportService reports, OrderService orderService,
                            CarService carService, MechanicService mechanicService) {
        this.reports = reports;
        this.orderService = orderService;
        this.carService = carService;
        this.mechanicService = mechanicService;
    }

    @GetMapping
    public String index() {
        return "redirect:/reports/orders";
    }

    /** Ремонтни поръчки по статус, автомобил и механик. */
    @GetMapping("/orders")
    public String orders(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                         @RequestParam(required = false) OrderStatus status,
                         @RequestParam(required = false) Long mechanicId,
                         @RequestParam(required = false) Long carId,
                         Model model) {
        Period period = Period.of(from, to);
        model.addAttribute("period", period);
        model.addAttribute("statusCounts", reports.ordersByStatus(period));
        model.addAttribute("orders", orderService.search(new OrderFilter(status, mechanicId, carId, period.from(), period.to())));
        model.addAttribute("status", status);
        model.addAttribute("mechanicId", mechanicId);
        model.addAttribute("carId", carId);
        model.addAttribute("statuses", OrderStatus.values());
        model.addAttribute("mechanics", mechanicService.findAllWithWorkload());
        model.addAttribute("cars", carService.search(null));
        return "reports/orders";
    }

    /** История на ремонтите за избран автомобил. */
    @GetMapping("/car-history")
    public String carHistory(@RequestParam(required = false) Long carId,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                             Model model) {
        model.addAttribute("cars", carService.search(null));
        model.addAttribute("carId", carId);
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        if (carId != null) {
            model.addAttribute("car", carService.findById(carId));
            var orders = orderService.search(new OrderFilter(null, null, carId, from, to));
            model.addAttribute("orders", orders);
            model.addAttribute("totalSpent", orders.stream()
                    .filter(o -> o.getStatus() == OrderStatus.COMPLETED || o.getStatus() == OrderStatus.DELIVERED)
                    .map(o -> o.getTotalAmount())
                    .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add));
        }
        return "reports/car-history";
    }

    /** Наличности и разход на резервни части. */
    @GetMapping("/parts")
    public String parts(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                        Model model) {
        Period period = Period.of(from, to);
        model.addAttribute("period", period);
        model.addAttribute("stock", reports.stockMovement(period));
        model.addAttribute("consumption", reports.partConsumption(period));
        model.addAttribute("received", reports.partsReceived(period));
        return "reports/parts";
    }

    /** Приходи от услуги и натовареност на механиците. */
    @GetMapping("/revenue")
    public String revenue(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                          Model model) {
        Period period = Period.of(from, to);
        model.addAttribute("period", period);
        model.addAttribute("summary", reports.revenue(period));
        var daily = reports.dailyRevenue(period);
        model.addAttribute("daily", daily);
        // данни за графиката - прости списъци, за да се сериализират лесно в JavaScript
        model.addAttribute("chartLabels", daily.stream().map(d -> d.date().toString()).toList());
        model.addAttribute("chartLabor", daily.stream().map(d -> d.labor().doubleValue()).toList());
        model.addAttribute("chartParts", daily.stream().map(d -> d.parts().doubleValue()).toList());
        model.addAttribute("mechanics", reports.mechanicLoad(period));
        return "reports/revenue";
    }
}
