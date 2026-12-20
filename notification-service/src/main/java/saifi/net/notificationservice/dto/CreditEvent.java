package saifi.net.notificationservice.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record CreditEvent(
        String eventId,
        String eventType,
        Instant occurredAt,
        String reference,
        String clientId,
        String clientName,
        BigDecimal montant,
        Integer dureeMois,
        String canal,
        String statut,
        String motif,
        String decidedBy,
        Instant createdAt,
        Instant decidedAt
) {
}
