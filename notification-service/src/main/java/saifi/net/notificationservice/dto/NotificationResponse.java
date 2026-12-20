package saifi.net.notificationservice.dto;

import saifi.net.notificationservice.entities.Notification;

import java.math.BigDecimal;
import java.time.Instant;

public record NotificationResponse(
        Long id,
        String eventId,
        String reference,
        String statut,
        String motif,
        String message,
        BigDecimal montant,
        Integer dureeMois,
        String canal,
        boolean read,
        Instant createdAt
) {
    public static NotificationResponse from(Notification entity) {
        return new NotificationResponse(
                entity.getId(),
                entity.getEventId(),
                entity.getReference(),
                entity.getStatut(),
                entity.getMotif(),
                entity.getMessage(),
                entity.getMontant(),
                entity.getDureeMois(),
                entity.getCanal(),
                entity.isReadFlag(),
                entity.getCreatedAt()
        );
    }
}
