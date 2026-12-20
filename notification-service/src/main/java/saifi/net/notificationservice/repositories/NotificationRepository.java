package saifi.net.notificationservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import saifi.net.notificationservice.entities.Notification;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    boolean existsByEventId(String eventId);
    List<Notification> findByClientIdOrderByCreatedAtDesc(String clientId);
    long countByClientIdAndReadFlagFalse(String clientId);
}
