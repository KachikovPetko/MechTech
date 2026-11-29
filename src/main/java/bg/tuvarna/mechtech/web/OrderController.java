package bg.tuvarna.mechtech.web;

import bg.tuvarna.mechtech.ai.DiagnosisAssistantService;
import bg.tuvarna.mechtech.ai.DiagnosisSuggestion;
import bg.tuvarna.mechtech.exception.BusinessException;
import bg.tuvarna.mechtech.model.AppUser;
import bg.tuvarna.mechtech.model.Car;
import bg.tuvarna.mechtech.model.MechanicProfile;
import bg.tuvarna.mechtech.model.RepairOrder;
import bg.tuvarna.mechtech.model.enums.OrderStatus;
import bg.tuvarna.mechtech.model.enums.Priority;
import bg.tuvarna.mechtech.model.enums.Role;
import bg.tuvarna.mechtech.model.enums.Specialization;
import bg.tuvarna.mechtech.security.CurrentUserService;
import bg.tuvarna.mechtech.service.CarService;
import bg.tuvarna.mechtech.service.InventoryService;
import bg.tuvarna.mechtech.service.MechanicService;
import bg.tuvarna.mechtech.service.OrderService;
import bg.tuvarna.mechtech.service.dto.OrderFilter;
import bg.tuvarna.mechtech.web.form.OrderForm;
import jakarta.validation.Valid;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orderService;
    private final CarService carService;
    private final MechanicService mechanicService;
    private final CurrentUserService currentUser;
    private final InventoryService inventory;
    private final DiagnosisAssistantService assistant;

    public OrderController(OrderService orderService, CarService carService,
                           MechanicService mechanicService, CurrentUserService currentUser,
                           InventoryService inventory, DiagnosisAssistantService assistant) {
        this.orderService = orderService;
        this.carService = carService;
        this.mechanicService = mechanicService;
        this.currentUser = currentUser;
        this.inventory = inventory;
        this.assistant = assistant;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public String list(@ModelAttribute("filter") OrderFilter filter, Model model) {
        model.addAttribute("orders", orderService.search(filter));
        model.addAttribute("statuses", OrderStatus.values());
        model.addAttribute("mechanics", mechanicService.findAllWithWorkload());
        return "orders/list";
    }

    /** Поръчките на влезлия механик. */
    @GetMapping("/my")
    @PreAuthorize("hasRole('MECHANIC')")
    public String myOrders(Model model) {
        AppUser user = currentUser.get();
        MechanicProfile profile = mechanicService.findByUsername(user.getUsername()).orElseThrow();
        model.addAttribute("orders", orderService.activeOrdersOfMechanic(profile.getId()));
        model.addAttribute("workload", mechanicService.workload(profile));
        return "orders/my";
    }

    @GetMapping("/new")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public String newForm(@RequestParam(required = false) Long carId, Model model) {
        OrderForm form = new OrderForm();
        if (carId != null) {
            Car car = carService.findById(carId);
            form.setCarId(carId);
            form.setMileage(car.getCurrentMileage());
        }
        model.addAttribute("orderForm", form);
        addFormOptions(model);
        return "orders/form";
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public String create(@Valid @ModelAttribute("orderForm") OrderForm form, BindingResult result,
                         Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                RepairOrder order = orderService.create(form);
                if (order.getMechanic() != null) {
                    redirect.addFlashAttribute("success", "Поръчка #" + order.getId() + " е създадена и разпределена към "
                            + order.getMechanic().getUser().getFullName());
                } else if (form.isAutoAssign()) {
                    redirect.addFlashAttribute("error", "Поръчка #" + order.getId()
                            + " е създадена, но няма свободен механик. Разпредели я ръчно.");
                } else {
                    redirect.addFlashAttribute("success", "Поръчка #" + order.getId() + " е създадена");
                }
                return "redirect:/orders/" + order.getId();
            } catch (BusinessException ex) {
                result.reject("business", ex.getMessage());
            }
        }
        addFormOptions(model);
        return "orders/form";
    }

    @GetMapping("/{id}")
    public String details(@PathVariable Long id, Model model) {
        RepairOrder order = orderService.findDetails(id);
        AppUser user = currentUser.get();
        checkCanView(order, user);
        model.addAttribute("order", order);
        model.addAttribute("transitions", orderService.allowedTransitions(order, user));
        boolean canEdit = !order.getStatus().isFinal() && order.getMechanic() != null
                && (user.getRole() == Role.ADMIN || orderService.isAssignedMechanic(order, user));
        model.addAttribute("canEdit", canEdit);
        if (canEdit) {
            model.addAttribute("parts", inventory.searchParts(null));
        }
        if (user.getRole() != Role.MECHANIC) {
            model.addAttribute("mechanics", mechanicService.findAllWithWorkload());
        }
        return "orders/details";
    }

    @PostMapping("/{id}/auto-assign")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public String autoAssign(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            if (orderService.autoAssign(id)) {
                redirect.addFlashAttribute("success", "Поръчката е разпределена автоматично");
            } else {
                redirect.addFlashAttribute("error", "Няма свободен механик с подходяща специализация");
            }
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/orders/" + id;
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public String assign(@PathVariable Long id, @RequestParam Long mechanicId, RedirectAttributes redirect) {
        try {
            orderService.assignTo(id, mechanicId);
            redirect.addFlashAttribute("success", "Поръчката е разпределена");
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/orders/" + id;
    }

    @PostMapping("/{id}/status")
    public String changeStatus(@PathVariable Long id, @RequestParam OrderStatus status, RedirectAttributes redirect) {
        try {
            orderService.changeStatus(id, status);
            redirect.addFlashAttribute("success", "Статусът е сменен на \"" + status.getLabel() + "\"");
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/orders/" + id;
    }

    /** AI предложение за диагностика - записва се към поръчката. */
    @PostMapping("/{id}/ai")
    public String aiSuggestion(@PathVariable Long id, RedirectAttributes redirect) {
        checkCanView(orderService.findDetails(id), currentUser.get());
        DiagnosisSuggestion suggestion = assistant.suggestForOrder(id);
        if (suggestion.fromLlm()) {
            redirect.addFlashAttribute("success", "AI предложението е готово (" + suggestion.modelName() + ")");
        } else {
            redirect.addFlashAttribute("error", "Езиковият модел не е достъпен - показано е предложение по ключови думи");
        }
        return "redirect:/orders/" + id;
    }

    /** Механикът вижда само поръчките, които са му разпределени. */
    private void checkCanView(RepairOrder order, AppUser user) {
        if (user.getRole() == Role.MECHANIC && !orderService.isAssignedMechanic(order, user)) {
            throw new AccessDeniedException("Поръчката не е твоя");
        }
    }

    private void addFormOptions(Model model) {
        model.addAttribute("cars", carService.search(null));
        model.addAttribute("priorities", Priority.values());
        model.addAttribute("specializations", Specialization.values());
    }
}
