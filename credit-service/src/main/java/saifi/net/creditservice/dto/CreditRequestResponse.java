package saifi.net.creditservice.dto;

import saifi.net.creditservice.entities.CreditChannel;
import saifi.net.creditservice.entities.CreditRequest;
import saifi.net.creditservice.entities.CreditStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record CreditRequestResponse(
        String reference,
        String clientId,
        String clientName,
        BigDecimal montant,
        Integer dureeMois,
        CreditChannel canal,
        CreditStatus statut,
        String motifDecision,
        String decidedBy,
        Instant createdAt,
        Instant decidedAt
) {
    public static CreditRequestResponse from(CreditRequest entity) {
        return new CreditRequestResponse(
                entity.getReference(),
                entity.getClientId(),
                entity.getClientName(),
                entity.getMontant(),
                entity.getDureeMois(),
                entity.getCanal(),
                entity.getStatut(),
                entity.getMotifDecision(),
                entity.getDecidedBy(),
                entity.getCreatedAt(),
                entity.getDecidedAt()
        );
    }
}
