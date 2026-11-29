package bg.tuvarna.mechtech.api;

import bg.tuvarna.mechtech.api.dto.ApiDtos.NotificationDto;
import bg.tuvarna.mechtech.security.CurrentUserService;
import bg.tuvarna.mechtech.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@Tag(name = "Известия")
public class NotificationApiController {

    private final NotificationService notifications;
    private final CurrentUserService currentUser;

    public NotificationApiController(NotificationService notifications, CurrentUserService currentUser) {
        this.notifications = notifications;
        this.currentUser = currentUser;
    }

    @GetMapping
    @Operation(summary = "Известията на текущия потребител")
    public List<NotificationDto> list() {
        return notifications.forUser(currentUser.get()).stream().map(NotificationDto::from).toList();
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Брой непрочетени известия")
    public Map<String, Long> unread() {
        return Map.of("unread", notifications.unreadCount(currentUser.get()));
    }

    @PostMapping("/{id}/read")
    @Operation(summary = "Маркиране на известие като прочетено")
    public ResponseEntity<Void> markRead(@PathVariable Long id) {
        notifications.markRead(id, currentUser.get());
        return ResponseEntity.noContent().build();
    }
}
