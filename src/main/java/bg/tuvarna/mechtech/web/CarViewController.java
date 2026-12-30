package bg.tuvarna.mechtech.web;

import bg.tuvarna.mechtech.exception.BusinessException;
import bg.tuvarna.mechtech.model.AppUser;
import bg.tuvarna.mechtech.model.RepairOrder;
import bg.tuvarna.mechtech.model.enums.CarZone;
import bg.tuvarna.mechtech.security.CurrentUserService;
import bg.tuvarna.mechtech.service.OrderService;
import bg.tuvarna.mechtech.service.ProblemLocator;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Arrays;
import java.util.List;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;

/** 3D изглед на колата с проблемните части - за сервиза и, през личен линк без вход, за собственика. */
@Controller
public class CarViewController {

    private final OrderService orders;
    private final ProblemLocator locator;
    private final CurrentUserService currentUser;

    public CarViewController(OrderService orders, ProblemLocator locator, CurrentUserService currentUser) {
        this.orders = orders;
        this.locator = locator;
        this.currentUser = currentUser;
    }

    @GetMapping("/orders/{id}/car")
    public String car(@PathVariable Long id, Model model) {
        RepairOrder order = viewable(id);
        model.addAttribute("order", order);
        CarView view = CarView.of(order, locator.locate(order));
        model.addAttribute("view", view);
        model.addAttribute("openGroups", view.zones().stream().map(CarZone::getGroup).collect(Collectors.toSet()));
        model.addAttribute("zoneGroups", Arrays.stream(CarZone.values()).collect(Collectors.groupingBy(
                CarZone::getGroup, TreeMap::new, Collectors.toList())));
        return "orders/car";
    }

    @PostMapping("/orders/{id}/zones")
    public String mark(@PathVariable Long id, @RequestParam(required = false) List<CarZone> zones,
                       @RequestParam(defaultValue = "false") boolean auto, RedirectAttributes redirect) {
        viewable(id);
        try {
            orders.markProblemZones(id, auto ? null : zones == null ? List.of() : zones);
            redirect.addFlashAttribute("success", auto ? "Частите пак се определят по описанието" : "Проблемните части са записани");
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/orders/" + id + "/car";
    }

    /** Страницата на собственика - без имена, телефони и вътрешна информация. */
    @GetMapping("/track/{token:[0-9a-f-]{36}}")
    public String owner(@PathVariable UUID token, Model model, HttpServletResponse response) {
        // линкът е личен: да не стига до търсачки и до сайтовете, от които се зареждат шрифтът и 3D библиотеката
        response.setHeader("X-Robots-Tag", "noindex, nofollow");
        response.setHeader("Referrer-Policy", "no-referrer");
        RepairOrder order = orders.findForOwner(token);
        model.addAttribute("order", order);
        model.addAttribute("view", CarView.of(order, locator.locate(order)));
        return "track";
    }

    private RepairOrder viewable(Long id) {
        RepairOrder order = orders.findDetails(id);
        AppUser user = currentUser.get();
        if (!orders.canView(order, user)) {
            throw new AccessDeniedException("Поръчката не е твоя");
        }
        return order;
    }
}
