package bg.tuvarna.mechtech.web;

import bg.tuvarna.mechtech.security.CurrentUserService;
import bg.tuvarna.mechtech.service.NotificationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/notifications")
public class NotificationController {

    private final NotificationService notifications;
    private final CurrentUserService currentUser;

    public NotificationController(NotificationService notifications, CurrentUserService currentUser) {
        this.notifications = notifications;
        this.currentUser = currentUser;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("notifications", notifications.forUser(currentUser.get()));
        return "notifications/list";
    }

    @PostMapping("/{id}/read")
    public String markRead(@PathVariable Long id, @RequestParam(required = false) Long orderId) {
        notifications.markRead(id, currentUser.get());
        return orderId != null ? "redirect:/orders/" + orderId : "redirect:/notifications";
    }

    @PostMapping("/read-all")
    public String markAllRead() {
        notifications.markAllRead(currentUser.get());
        return "redirect:/notifications";
    }
}
