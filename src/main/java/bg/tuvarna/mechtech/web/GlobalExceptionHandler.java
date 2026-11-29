package bg.tuvarna.mechtech.web;

import bg.tuvarna.mechtech.exception.BusinessException;
import bg.tuvarna.mechtech.exception.NotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Хваща грешките от контролерите за графичния интерфейс и показва страница с грешка. */
@ControllerAdvice(basePackages = "bg.tuvarna.mechtech.web")
public class GlobalExceptionHandler {

    private static final Logger log = LogManager.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String notFound(NotFoundException ex, Model model) {
        model.addAttribute("title", "Не е намерено");
        model.addAttribute("message", ex.getMessage());
        return "error/general";
    }

    @ExceptionHandler(BusinessException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String business(BusinessException ex, Model model) {
        model.addAttribute("title", "Операцията не може да се изпълни");
        model.addAttribute("message", ex.getMessage());
        return "error/general";
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String conflict(ObjectOptimisticLockingFailureException ex, Model model, HttpServletRequest request) {
        log.warn("Конфликт при едновременна промяна: {}", request.getRequestURI());
        model.addAttribute("title", "Някой друг промени данните");
        model.addAttribute("message", "Записът беше променен от друг потребител докато работеше по него. "
                + "Презареди страницата и опитай пак.");
        return "error/general";
    }
}
