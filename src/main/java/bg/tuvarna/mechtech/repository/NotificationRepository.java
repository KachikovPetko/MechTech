package bg.tuvarna.mechtech.repository;

import bg.tuvarna.mechtech.model.Notification;
import bg.tuvarna.mechtech.model.enums.NotificationType;
import bg.tuvarna.mechtech.model.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    /** Известия към потребителя лично или към ролята му. */
    @Query("""
            select n from Notification n
            where n.recipient.id = :userId or n.recipientRole = :role
            order by n.createdAt desc
            """)
    List<Notification> findForUser(Long userId, Role role);

    @Query("""
            select count(n) from Notification n
            where (n.recipient.id = :userId or n.recipientRole = :role) and n.read = false
            """)
    long countUnreadForUser(Long userId, Role role);

    boolean existsByTypeAndPartIdAndReadFalse(NotificationType type, Long partId);

    long countByReadFalse();
}
