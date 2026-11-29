package bg.tuvarna.mechtech.web;

import bg.tuvarna.mechtech.exception.BusinessException;
import bg.tuvarna.mechtech.model.Customer;
import bg.tuvarna.mechtech.service.CarService;
import bg.tuvarna.mechtech.service.CustomerService;
import bg.tuvarna.mechtech.web.form.CarForm;
import bg.tuvarna.mechtech.web.form.CustomerForm;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Регистриране на клиенти и техните автомобили - рецепционист (и администратор). */
@Controller
@RequestMapping("/customers")
@PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
public class CustomerController {

    private final CustomerService customerService;
    private final CarService carService;

    public CustomerController(CustomerService customerService, CarService carService) {
        this.customerService = customerService;
        this.carService = carService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String q, Model model) {
        model.addAttribute("customers", customerService.search(q));
        model.addAttribute("q", q);
        return "customers/list";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("customerForm", new CustomerForm());
        return "customers/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("customerForm") CustomerForm form, BindingResult result,
                         RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return "customers/form";
        }
        Customer customer = customerService.create(form);
        redirect.addFlashAttribute("success", "Клиентът е регистриран. Сега добави автомобила му.");
        return "redirect:/customers/" + customer.getId() + "/cars/new";
    }

    @GetMapping("/{id}")
    public String details(@PathVariable Long id, Model model) {
        model.addAttribute("customer", customerService.findWithCars(id));
        return "customers/details";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("customerId", id);
        model.addAttribute("customerForm", customerService.toForm(customerService.findById(id)));
        return "customers/form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("customerForm") CustomerForm form,
                         BindingResult result, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("customerId", id);
            return "customers/form";
        }
        customerService.update(id, form);
        redirect.addFlashAttribute("success", "Данните на клиента са обновени");
        return "redirect:/customers/" + id;
    }

    // ----- автомобили на клиента -----

    @GetMapping("/{id}/cars/new")
    public String newCarForm(@PathVariable Long id, Model model) {
        model.addAttribute("customer", customerService.findById(id));
        model.addAttribute("carForm", new CarForm());
        return "cars/form";
    }

    @PostMapping("/{id}/cars")
    public String createCar(@PathVariable Long id, @Valid @ModelAttribute("carForm") CarForm form,
                            BindingResult result, Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                carService.create(id, form);
                redirect.addFlashAttribute("success", "Автомобилът " + CarService.normalizePlate(form.getLicensePlate())
                        + " е регистриран");
                return "redirect:/customers/" + id;
            } catch (BusinessException ex) {
                result.reject("business", ex.getMessage());
            }
        }
        model.addAttribute("customer", customerService.findById(id));
        return "cars/form";
    }
}
