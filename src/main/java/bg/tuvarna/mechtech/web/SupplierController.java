package bg.tuvarna.mechtech.web;

import bg.tuvarna.mechtech.exception.BusinessException;
import bg.tuvarna.mechtech.service.InventoryService;
import bg.tuvarna.mechtech.web.form.SupplierForm;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/suppliers")
@PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
public class SupplierController {

    private final InventoryService inventory;

    public SupplierController(InventoryService inventory) {
        this.inventory = inventory;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("suppliers", inventory.suppliers());
        if (!model.containsAttribute("supplierForm")) {
            model.addAttribute("supplierForm", new SupplierForm());
        }
        return "suppliers/list";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("supplierForm") SupplierForm form, BindingResult result,
                         Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                inventory.createSupplier(form);
                redirect.addFlashAttribute("success", "Доставчикът е добавен");
                return "redirect:/suppliers";
            } catch (BusinessException ex) {
                result.reject("business", ex.getMessage());
            }
        }
        model.addAttribute("suppliers", inventory.suppliers());
        return "suppliers/list";
    }
}
