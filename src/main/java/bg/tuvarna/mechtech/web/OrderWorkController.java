package bg.tuvarna.mechtech.web;

import bg.tuvarna.mechtech.exception.BusinessException;
import bg.tuvarna.mechtech.service.OrderWorkService;
import bg.tuvarna.mechtech.service.OrderWorkService.IssueResult;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

/** Действия на механика по поръчка: диагностика, труд, части. */
@Controller
@RequestMapping("/orders/{id}")
@PreAuthorize("hasAnyRole('ADMIN', 'MECHANIC')")
public class OrderWorkController {

    private final OrderWorkService workService;

    public OrderWorkController(OrderWorkService workService) {
        this.workService = workService;
    }

    @PostMapping("/diagnosis")
    public String diagnosis(@PathVariable Long id, @RequestParam String diagnosis, RedirectAttributes redirect) {
        return run(id, redirect, "Диагностиката е записана", () -> workService.saveDiagnosis(id, diagnosis));
    }

    @PostMapping("/labor")
    public String addLabor(@PathVariable Long id, @RequestParam String description,
                           @RequestParam BigDecimal hours, RedirectAttributes redirect) {
        return run(id, redirect, "Трудът е добавен", () -> workService.addLabor(id, description, hours));
    }

    @PostMapping("/labor/{laborId}/delete")
    public String removeLabor(@PathVariable Long id, @PathVariable Long laborId, RedirectAttributes redirect) {
        return run(id, redirect, "Записът е изтрит", () -> workService.removeLabor(id, laborId));
    }

    @PostMapping("/parts")
    public String issuePart(@PathVariable Long id, @RequestParam Long partId, @RequestParam int quantity,
                            RedirectAttributes redirect) {
        try {
            IssueResult result = workService.issuePart(id, partId, quantity);
            if (result == IssueResult.ISSUED) {
                redirect.addFlashAttribute("success", "Частта е изписана към поръчката");
            } else {
                redirect.addFlashAttribute("error", "Няма достатъчна наличност. Поръчката е в \"Чака части\" "
                        + "и е изпратено известие до рецепцията.");
            }
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/orders/" + id;
    }

    @PostMapping("/parts/{orderPartId}/return")
    public String returnPart(@PathVariable Long id, @PathVariable Long orderPartId, RedirectAttributes redirect) {
        return run(id, redirect, "Частта е върната в склада", () -> workService.returnPart(id, orderPartId));
    }

    private String run(Long id, RedirectAttributes redirect, String successMessage, Runnable action) {
        try {
            action.run();
            redirect.addFlashAttribute("success", successMessage);
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/orders/" + id;
    }
}
