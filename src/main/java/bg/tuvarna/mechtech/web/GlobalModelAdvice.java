package bg.tuvarna.mechtech.web;

import bg.tuvarna.mechtech.model.AppUser;
import bg.tuvarna.mechtech.security.CurrentUserService;
import bg.tuvarna.mechtech.service.NotificationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Добавя текущия потребител, броя непрочетени известия и текущия раздел към всеки изглед (за навигацията). */
@ControllerAdvice(basePackages = "bg.tuvarna.mechtech.web")
public class GlobalModelAdvice {

    private final CurrentUserService currentUserService;
    private final NotificationService notificationService;

    public GlobalModelAdvice(CurrentUserService currentUserService, NotificationService notificationService) {
        this.currentUserService = currentUserService;
        this.notificationService = notificationService;
    }

    @ModelAttribute
    public void addCommonAttributes(Model model, HttpServletRequest request) {
        AppUser user = currentUserService.find().orElse(null);
        model.addAttribute("currentUser", user);
        model.addAttribute("unreadNotifications", user != null ? notificationService.unreadCount(user) : 0L);
        model.addAttribute("navSection", navSection(request.getRequestURI().substring(request.getContextPath().length())));
    }

    /** Първата част от адреса - по нея навигацията отбелязва къде се намира потребителят. */
    static String navSection(String path) {
        String[] parts = StringUtils.tokenizeToStringArray(path, "/;");
        if (parts.length == 0) {
            return "home";
        }
        return path.equals("/mechanics/me") ? "me" : parts[0];
    }
}
