package saifi.net.auditservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import saifi.net.auditservice.entities.AuditEntry;

import java.util.List;

public interface AuditEntryRepository extends JpaRepository<AuditEntry, Long> {
    boolean existsByEventId(String eventId);
    List<AuditEntry> findByReferenceOrderByOccurredAtAsc(String reference);
    List<AuditEntry> findTop100ByOrderByOccurredAtDesc();
}
