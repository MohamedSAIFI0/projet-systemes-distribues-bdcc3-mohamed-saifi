package saifi.net.auditservice.dto;

import saifi.net.auditservice.entities.AuditEntry;

import java.math.BigDecimal;
import java.time.Instant;

public record AuditEntryResponse(
        Long id,
        String eventId,
        String eventType,
        String reference,
        String clientName,
        String actor,
        String canal,
        String statut,
        BigDecimal montant,
        Integer dureeMois,
        String motif,
        Instant occurredAt,
        Instant recordedAt
) {
    public static AuditEntryResponse from(AuditEntry entry) {
        return new AuditEntryResponse(
                entry.getId(),
                entry.getEventId(),
                entry.getEventType(),
                entry.getReference(),
                entry.getClientName(),
                entry.getActor(),
                entry.getCanal(),
                entry.getStatut(),
                entry.getMontant(),
                entry.getDureeMois(),
                entry.getMotif(),
                entry.getOccurredAt(),
                entry.getRecordedAt()
        );
    }
}
