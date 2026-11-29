package bg.tuvarna.mechtech.security;

import bg.tuvarna.mechtech.service.EventLogService;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

/** Записва успешните и неуспешните опити за вход в лога за събития. */
@Component
public class AuthenticationEventsListener {

    private final EventLogService eventLog;

    public AuthenticationEventsListener(EventLogService eventLog) {
        this.eventLog = eventLog;
    }

    @EventListener
    public void onSuccess(AuthenticationSuccessEvent event) {
        eventLog.log(event.getAuthentication().getName(), "LOGIN", "успешен вход");
    }

    @EventListener
    public void onFailure(AbstractAuthenticationFailureEvent event) {
        eventLog.log(event.getAuthentication().getName(), "LOGIN_FAILED",
                event.getException().getClass().getSimpleName());
    }
}
