package bg.tuvarna.mechtech.web;

import bg.tuvarna.mechtech.model.MechanicProfile;
import bg.tuvarna.mechtech.model.enums.Specialization;
import bg.tuvarna.mechtech.service.MechanicService;
import bg.tuvarna.mechtech.web.form.MechanicProfileForm;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Профили на механиците - специализация и заетост. */
@Controller
@RequestMapping("/mechanics")
public class MechanicController {

    private final MechanicService mechanicService;

    public MechanicController(MechanicService mechanicService) {
        this.mechanicService = mechanicService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public String list(Model model) {
        model.addAttribute("mechanics", mechanicService.findAllWithWorkload());
        return "mechanics/list";
    }

    @GetMapping("/{id}/edit")
    @PreAuthorize("hasRole('ADMIN')")
    public String editForm(@PathVariable Long id, Model model) {
        MechanicProfile profile = mechanicService.findById(id);
        model.addAttribute("profile", profile);
        model.addAttribute("profileForm", mechanicService.toForm(profile));
        model.addAttribute("specializations", Specialization.values());
        return "mechanics/edit";
    }

    @PostMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("profileForm") MechanicProfileForm form,
                         BindingResult result, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("profile", mechanicService.findById(id));
            model.addAttribute("specializations", Specialization.values());
            return "mechanics/edit";
        }
        mechanicService.updateProfile(id, form);
        redirect.addFlashAttribute("success", "Профилът е обновен");
        return "redirect:/mechanics";
    }

    /** Механикът вижда собствения си профил и натоварване. */
    @GetMapping("/me")
    @PreAuthorize("hasRole('MECHANIC')")
    public String myProfile(Authentication auth, Model model) {
        MechanicProfile profile = mechanicService.findByUsername(auth.getName()).orElseThrow();
        model.addAttribute("workload", mechanicService.workload(profile));
        return "mechanics/me";
    }

    @PostMapping("/me/availability")
    @PreAuthorize("hasRole('MECHANIC')")
    public String setAvailability(@RequestParam boolean available, Authentication auth,
                                  RedirectAttributes redirect) {
        mechanicService.setAvailability(auth.getName(), available);
        redirect.addFlashAttribute("success", available ? "Отбелязан си като на линия" : "Отбелязан си като отсъстващ");
        return "redirect:/mechanics/me";
    }
}
