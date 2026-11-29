package bg.tuvarna.mechtech.web;

import bg.tuvarna.mechtech.exception.BusinessException;
import bg.tuvarna.mechtech.model.Car;
import bg.tuvarna.mechtech.service.CarService;
import bg.tuvarna.mechtech.service.OrderService;
import bg.tuvarna.mechtech.web.form.CarForm;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/cars")
public class CarController {

    private final CarService carService;
    private final OrderService orderService;

    public CarController(CarService carService, OrderService orderService) {
        this.carService = carService;
        this.orderService = orderService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public String list(@RequestParam(required = false) String q, Model model) {
        model.addAttribute("cars", carService.search(q));
        model.addAttribute("q", q);
        return "cars/list";
    }

    /** Детайли за колата - достъпно и за механиците (виждат историята ѝ). */
    @GetMapping("/{id}")
    public String details(@PathVariable Long id, Model model) {
        model.addAttribute("car", carService.findById(id));
        model.addAttribute("history", orderService.historyForCar(id));
        return "cars/details";
    }

    @GetMapping("/{id}/edit")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public String editForm(@PathVariable Long id, Model model) {
        Car car = carService.findById(id);
        model.addAttribute("car", car);
        model.addAttribute("customer", car.getOwner());
        model.addAttribute("carForm", carService.toForm(car));
        return "cars/form";
    }

    @PostMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("carForm") CarForm form,
                         BindingResult result, Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                carService.update(id, form);
                redirect.addFlashAttribute("success", "Автомобилът е обновен");
                return "redirect:/cars/" + id;
            } catch (BusinessException ex) {
                result.reject("business", ex.getMessage());
            }
        }
        Car car = carService.findById(id);
        model.addAttribute("car", car);
        model.addAttribute("customer", car.getOwner());
        return "cars/form";
    }
}
