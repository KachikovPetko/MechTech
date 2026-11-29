package bg.tuvarna.mechtech.web;

import bg.tuvarna.mechtech.model.AppUser;
import bg.tuvarna.mechtech.security.CurrentUserService;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Добавя текущия потребител към всеки изглед (за навигацията). */
@ControllerAdvice(basePackages = "bg.tuvarna.mechtech.web")
public class GlobalModelAdvice {

    private final CurrentUserService currentUserService;

    public GlobalModelAdvice(CurrentUserService currentUserService) {
        this.currentUserService = currentUserService;
    }

    @ModelAttribute("currentUser")
    public AppUser currentUser() {
        return currentUserService.find().orElse(null);
    }
}
