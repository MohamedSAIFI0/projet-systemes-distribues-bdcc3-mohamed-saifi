package saifi.net.auditservice.services;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import saifi.net.auditservice.dto.AuditEntryResponse;
import saifi.net.auditservice.dto.CreditEvent;
import saifi.net.auditservice.entities.AuditEntry;
import saifi.net.auditservice.repositories.AuditEntryRepository;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
public class AuditService {

    private final AuditEntryRepository repository;

    public AuditService(AuditEntryRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public boolean recordEvent(CreditEvent event) {
        if (event.eventId() == null || event.eventId().isBlank()) {
            log.warn("Ignoring audit event without eventId for reference {}", event.reference());
            return false;
        }
        if (repository.existsByEventId(event.eventId())) {
            log.info("Duplicate audit event ignored (eventId={})", event.eventId());
            return false;
        }

        String actor = (event.decidedBy() != null && !event.decidedBy().isBlank())
                ? event.decidedBy()
                : event.clientName();

        AuditEntry entry = AuditEntry.builder()
                .eventId(event.eventId())
                .eventType(event.eventType())
                .reference(event.reference())
                .clientId(event.clientId())
                .clientName(event.clientName())
                .actor(actor)
                .canal(event.canal())
                .statut(event.statut())
                .montant(event.montant())
                .dureeMois(event.dureeMois())
                .motif(event.motif())
                .occurredAt(event.occurredAt() != null ? event.occurredAt() : Instant.now())
                .recordedAt(Instant.now())
                .build();

        try {
            repository.save(entry);
            return true;
        } catch (DataIntegrityViolationException ex) {
            log.info("Duplicate audit event ignored by unique constraint (eventId={})", event.eventId());
            return false;
        }
    }

    @Transactional(readOnly = true)
    public List<AuditEntryResponse> findByReference(String reference) {
        return repository.findByReferenceOrderByOccurredAtAsc(reference).stream()
                .map(AuditEntryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AuditEntryResponse> findRecent() {
        return repository.findTop100ByOrderByOccurredAtDesc().stream()
                .map(AuditEntryResponse::from)
                .toList();
    }
}
