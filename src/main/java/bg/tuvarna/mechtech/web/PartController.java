package bg.tuvarna.mechtech.web;

import bg.tuvarna.mechtech.exception.BusinessException;
import bg.tuvarna.mechtech.model.Part;
import bg.tuvarna.mechtech.service.InventoryService;
import bg.tuvarna.mechtech.web.form.DeliveryForm;
import bg.tuvarna.mechtech.web.form.PartForm;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

/** Склад с резервни части и приемане на доставки. */
@Controller
@RequestMapping("/parts")
public class PartController {

    private final InventoryService inventory;

    public PartController(InventoryService inventory) {
        this.inventory = inventory;
    }

    /** Наличностите се виждат от всички - механикът трябва да знае какво има. */
    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(defaultValue = "false") boolean lowOnly, Model model) {
        model.addAttribute("parts", lowOnly ? inventory.lowStockParts() : inventory.searchParts(q));
        model.addAttribute("q", q);
        model.addAttribute("lowOnly", lowOnly);
        return "parts/list";
    }

    @GetMapping("/new")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public String newForm(Model model) {
        model.addAttribute("partForm", new PartForm());
        return "parts/form";
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public String create(@Valid @ModelAttribute("partForm") PartForm form, BindingResult result,
                         RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                Part part = inventory.createPart(form);
                redirect.addFlashAttribute("success", "Частта " + part.getName() + " е добавена. Сега заприходи доставка.");
                return "redirect:/parts/deliveries/new?partId=" + part.getId();
            } catch (BusinessException ex) {
                result.reject("business", ex.getMessage());
            }
        }
        return "parts/form";
    }

    @GetMapping("/{id}/edit")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("partId", id);
        model.addAttribute("partForm", inventory.toForm(inventory.findPart(id)));
        return "parts/form";
    }

    @PostMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("partForm") PartForm form,
                         BindingResult result, Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                inventory.updatePart(id, form);
                redirect.addFlashAttribute("success", "Частта е обновена");
                return "redirect:/parts";
            } catch (BusinessException ex) {
                result.reject("business", ex.getMessage());
            }
        }
        model.addAttribute("partId", id);
        return "parts/form";
    }

    // ------------------------------------------------------------ доставки

    @GetMapping("/deliveries")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public String deliveries(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                             Model model) {
        model.addAttribute("deliveries", inventory.deliveries(from, to));
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        return "parts/deliveries";
    }

    @GetMapping("/deliveries/new")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public String newDelivery(@RequestParam(required = false) Long partId, Model model) {
        DeliveryForm form = new DeliveryForm();
        form.setPartId(partId);
        model.addAttribute("deliveryForm", form);
        addDeliveryOptions(model);
        return "parts/delivery-form";
    }

    @PostMapping("/deliveries")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public String receive(@Valid @ModelAttribute("deliveryForm") DeliveryForm form, BindingResult result,
                          Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            addDeliveryOptions(model);
            return "parts/delivery-form";
        }
        inventory.receiveDelivery(form);
        redirect.addFlashAttribute("success", "Доставката е заприходена");
        return "redirect:/parts";
    }

    private void addDeliveryOptions(Model model) {
        model.addAttribute("parts", inventory.searchParts(null));
        model.addAttribute("suppliers", inventory.suppliers());
    }
}
