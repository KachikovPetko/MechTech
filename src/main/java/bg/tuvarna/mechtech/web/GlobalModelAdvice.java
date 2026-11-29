package bg.tuvarna.mechtech.web;

import bg.tuvarna.mechtech.model.AppUser;
import bg.tuvarna.mechtech.security.CurrentUserService;
import bg.tuvarna.mechtech.service.NotificationService;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Добавя текущия потребител и броя непрочетени известия към всеки изглед (за навигацията). */
@ControllerAdvice(basePackages = "bg.tuvarna.mechtech.web")
public class GlobalModelAdvice {

    private final CurrentUserService currentUserService;
    private final NotificationService notificationService;

    public GlobalModelAdvice(CurrentUserService currentUserService, NotificationService notificationService) {
        this.currentUserService = currentUserService;
        this.notificationService = notificationService;
    }

    @ModelAttribute
    public void addCommonAttributes(Model model) {
        AppUser user = currentUserService.find().orElse(null);
        model.addAttribute("currentUser", user);
        model.addAttribute("unreadNotifications", user != null ? notificationService.unreadCount(user) : 0L);
    }
}
