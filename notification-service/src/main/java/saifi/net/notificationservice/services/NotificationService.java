package saifi.net.notificationservice.services;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import saifi.net.notificationservice.dto.CreditEvent;
import saifi.net.notificationservice.dto.NotificationResponse;
import saifi.net.notificationservice.entities.Notification;
import saifi.net.notificationservice.repositories.NotificationRepository;

import java.text.NumberFormat;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;

@Slf4j
@Service
public class NotificationService {

    private final NotificationRepository repository;

    public NotificationService(NotificationRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public boolean recordDecisionEvent(CreditEvent event) {
        if (event.eventId() == null || event.eventId().isBlank()) {
            log.warn("Ignoring credit decision event without eventId for reference {}", event.reference());
            return false;
        }
        if (repository.existsByEventId(event.eventId())) {
            log.info("Duplicate event ignored (eventId={})", event.eventId());
            return false;
        }

        Notification notification = Notification.builder()
                .eventId(event.eventId())
                .reference(event.reference())
                .clientId(event.clientId())
                .statut(event.statut())
                .motif(event.motif())
                .message(buildMessage(event))
                .montant(event.montant())
                .dureeMois(event.dureeMois())
                .canal(event.canal())
                .readFlag(false)
                .createdAt(event.occurredAt() != null ? event.occurredAt() : Instant.now())
                .build();

        try {
            repository.save(notification);
            return true;
        } catch (DataIntegrityViolationException ex) {
            log.info("Duplicate event ignored by unique constraint (eventId={})", event.eventId());
            return false;
        }
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> findByClient(String clientId) {
        return repository.findByClientIdOrderByCreatedAtDesc(clientId).stream()
                .map(NotificationResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public long countUnreadByClient(String clientId) {
        return repository.countByClientIdAndReadFlagFalse(clientId);
    }

    @Transactional
    public NotificationResponse markAsRead(Long id, String clientId) {
        Notification notification = repository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Notification introuvable : " + id));
        if (!notification.getClientId().equals(clientId)) {
            throw new AccessDeniedException("Vous ne pouvez modifier que vos propres notifications");
        }
        notification.setReadFlag(true);
        return NotificationResponse.from(repository.save(notification));
    }

    private String buildMessage(CreditEvent event) {
        String decisionLabel = "ACCEPTEE".equalsIgnoreCase(event.statut()) ? "acceptée" : "refusée";
        String amountText = event.montant() != null
                ? NumberFormat.getNumberInstance(Locale.FRANCE).format(event.montant()) + " DH"
                : "";
        String motifPart = (event.motif() != null && !event.motif().isBlank())
                ? " Motif : " + event.motif()
                : "";
        return "Votre demande de crédit " + event.reference()
                + (amountText.isEmpty() ? "" : " de " + amountText)
                + " a été " + decisionLabel + "." + motifPart;
    }
}
