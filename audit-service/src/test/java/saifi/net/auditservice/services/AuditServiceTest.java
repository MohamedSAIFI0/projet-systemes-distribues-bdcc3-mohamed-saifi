package saifi.net.auditservice.services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import saifi.net.auditservice.dto.CreditEvent;
import saifi.net.auditservice.entities.AuditEntry;
import saifi.net.auditservice.repositories.AuditEntryRepository;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditServiceTest {

    @Mock
    private AuditEntryRepository repository;

    private AuditService service;

    @BeforeEach
    void setUp() {
        service = new AuditService(repository);
    }

    @Test
    void recordEventStoresOncePerEventId() {
        CreditEvent created = new CreditEvent(
                "evt-created-1",
                "CREDIT_CREATED",
                Instant.now(),
                "CRD-20261220-ABC123",
                "client-1",
                "Mohamed Saifi",
                new BigDecimal("40000"),
                24,
                "ANGULAR",
                "EN_ATTENTE",
                null,
                null,
                Instant.now(),
                null
        );

        when(repository.existsByEventId("evt-created-1")).thenReturn(false, true);
        when(repository.save(any(AuditEntry.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThat(service.recordEvent(created)).isTrue();
        assertThat(service.recordEvent(created)).isFalse();
        verify(repository, times(1)).save(any(AuditEntry.class));
    }
}
