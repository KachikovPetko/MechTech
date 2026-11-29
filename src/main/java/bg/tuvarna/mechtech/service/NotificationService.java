package bg.tuvarna.mechtech.service;

import bg.tuvarna.mechtech.exception.NotFoundException;
import bg.tuvarna.mechtech.model.AppUser;
import bg.tuvarna.mechtech.model.Notification;
import bg.tuvarna.mechtech.model.Part;
import bg.tuvarna.mechtech.model.RepairOrder;
import bg.tuvarna.mechtech.model.enums.NotificationType;
import bg.tuvarna.mechtech.model.enums.Role;
import bg.tuvarna.mechtech.repository.NotificationRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Известия към потребителите - записват се в базата и се показват в менюто (камбанката). */
@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public Notification notifyRole(Role role, NotificationType type, String message, RepairOrder order, Part part) {
        Notification n = build(type, message, order, part);
        n.setRecipientRole(role);
        return notificationRepository.save(n);
    }

    @Transactional
    public Notification notifyUser(AppUser user, NotificationType type, String message, RepairOrder order) {
        Notification n = build(type, message, order, null);
        n.setRecipient(user);
        return notificationRepository.save(n);
    }

    /** Администраторът вижда всички известия, останалите - своите и тези към ролята им. */
    @Transactional(readOnly = true)
    public List<Notification> forUser(AppUser user) {
        if (user.getRole() == Role.ADMIN) {
            return notificationRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"));
        }
        return notificationRepository.findForUser(user.getId(), user.getRole());
    }

    @Transactional(readOnly = true)
    public long unreadCount(AppUser user) {
        if (user.getRole() == Role.ADMIN) {
            return notificationRepository.countByReadFalse();
        }
        return notificationRepository.countUnreadForUser(user.getId(), user.getRole());
    }

    @Transactional(readOnly = true)
    public boolean hasUnreadLowStock(Long partId) {
        return notificationRepository.existsByTypeAndPartIdAndReadFalse(NotificationType.LOW_STOCK, partId);
    }

    @Transactional
    public void markRead(Long id, AppUser user) {
        Notification n = notificationRepository.findById(id).orElseThrow(() -> new NotFoundException("Известие", id));
        if (!isVisibleTo(n, user)) {
            throw new AccessDeniedException("Известието не е за теб");
        }
        n.setRead(true);
    }

    @Transactional
    public void markAllRead(AppUser user) {
        forUser(user).forEach(n -> n.setRead(true));
    }

    private boolean isVisibleTo(Notification n, AppUser user) {
        return user.getRole() == Role.ADMIN
                || (n.getRecipient() != null && n.getRecipient().getId().equals(user.getId()))
                || n.getRecipientRole() == user.getRole();
    }

    private Notification build(NotificationType type, String message, RepairOrder order, Part part) {
        Notification n = new Notification();
        n.setType(type);
        n.setMessage(message.length() > 500 ? message.substring(0, 497) + "..." : message);
        n.setOrder(order);
        n.setPart(part);
        return n;
    }
}
