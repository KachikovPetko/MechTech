package bg.tuvarna.mechtech.web;

import bg.tuvarna.mechtech.exception.BusinessException;
import bg.tuvarna.mechtech.model.enums.Role;
import bg.tuvarna.mechtech.model.enums.Specialization;
import bg.tuvarna.mechtech.service.UserService;
import bg.tuvarna.mechtech.web.form.UserForm;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/** Управление на служителите - само за администратор. */
@Controller
@RequestMapping("/admin/users")
public class AdminUserController {

    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("users", userService.findAll());
        return "admin/users";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("userForm", new UserForm());
        addOptions(model);
        return "admin/user-form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("userForm") UserForm form, BindingResult result,
                         Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                userService.createStaff(form);
                redirect.addFlashAttribute("success", "Служителят " + form.getFullName() + " е създаден");
                return "redirect:/admin/users";
            } catch (BusinessException ex) {
                result.reject("business", ex.getMessage());
            }
        }
        addOptions(model);
        return "admin/user-form";
    }

    @PostMapping("/{id}/enabled")
    public String toggleEnabled(@PathVariable Long id, @RequestParam boolean enabled,
                                Authentication auth, RedirectAttributes redirect) {
        try {
            userService.setEnabled(id, enabled, auth.getName());
            redirect.addFlashAttribute("success", enabled ? "Акаунтът е активиран" : "Акаунтът е деактивиран");
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/{id}/password")
    public String resetPassword(@PathVariable Long id, @RequestParam String newPassword,
                                RedirectAttributes redirect) {
        try {
            userService.resetPassword(id, newPassword);
            redirect.addFlashAttribute("success", "Паролата е сменена");
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/users";
    }

    private void addOptions(Model model) {
        model.addAttribute("roles", List.of(Role.RECEPTIONIST, Role.MECHANIC));
        model.addAttribute("specializations", Specialization.values());
    }
}
