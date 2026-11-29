package bg.tuvarna.mechtech.service;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/**
 * Модул за регистриране на събития в системата.
 * Пише в отделен Log4j2 логър SYSTEM_EVENTS -> logs/events.log
 * Формат: потребител | действие | детайли
 */
@Service
public class EventLogService {

    private static final Logger EVENTS = LogManager.getLogger("SYSTEM_EVENTS");

    public void log(String action, String details) {
        log(currentUsername(), action, details);
    }

    public void log(String username, String action, String details) {
        EVENTS.info("{} | {} | {}", username, action, details);
    }

    public void warn(String action, String details) {
        EVENTS.warn("{} | {} | {}", currentUsername(), action, details);
    }

    private String currentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.isAuthenticated() ? auth.getName() : "system";
    }
}
