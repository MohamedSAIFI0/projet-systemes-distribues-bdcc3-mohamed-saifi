package saifi.net.notificationservice.services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import saifi.net.notificationservice.dto.CreditEvent;
import saifi.net.notificationservice.entities.Notification;
import saifi.net.notificationservice.repositories.NotificationRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository repository;

    private NotificationService service;

    @BeforeEach
    void setUp() {
        service = new NotificationService(repository);
    }

    @Test
    void recordDecisionEventIsIdempotentByEventId() {
        CreditEvent event = new CreditEvent(
                "evt-123",
                "CREDIT_DECIDED",
                Instant.now(),
                "CRD-20261220-ABC123",
                "client-1",
                "Mohamed Saifi",
                new BigDecimal("50000"),
                24,
                "TELEGRAM",
                "ACCEPTEE",
                "Dossier conforme",
                "Karim",
                Instant.now().minusSeconds(60),
                Instant.now()
        );

        when(repository.existsByEventId("evt-123")).thenReturn(false, true);
        when(repository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThat(service.recordDecisionEvent(event)).isTrue();
        assertThat(service.recordDecisionEvent(event)).isFalse();
        verify(repository, times(1)).save(any(Notification.class));
    }

    @Test
    void markAsReadRejectsOtherClient() {
        Notification notification = Notification.builder()
                .id(1L)
                .eventId("evt-1")
                .reference("CRD-1")
                .clientId("client-1")
                .statut("REFUSEE")
                .message("Refus")
                .readFlag(false)
                .createdAt(Instant.now())
                .build();
        when(repository.findById(1L)).thenReturn(Optional.of(notification));

        assertThatThrownBy(() -> service.markAsRead(1L, "client-2"))
                .isInstanceOf(AccessDeniedException.class);
    }
}
