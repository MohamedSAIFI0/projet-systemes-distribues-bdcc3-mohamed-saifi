package saifi.net.creditservice.services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import saifi.net.creditservice.dto.CreditRequestResponse;
import saifi.net.creditservice.dto.DashboardResponse;
import saifi.net.creditservice.dto.DecisionRequestDto;
import saifi.net.creditservice.entities.CreditChannel;
import saifi.net.creditservice.entities.CreditRequest;
import saifi.net.creditservice.entities.CreditStatus;
import saifi.net.creditservice.events.CreditDomainEvent;
import saifi.net.creditservice.exceptions.BusinessRuleException;
import saifi.net.creditservice.exceptions.ConflictException;
import saifi.net.creditservice.repositories.CreditRequestRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CreditServiceTest {

    @Mock
    private CreditRequestRepository repository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private CreditService creditService;

    @BeforeEach
    void setUp() {
        creditService = new CreditService(repository, eventPublisher, "credit.created", "credit.decided");
    }

    @Test
    void createRequestGeneratesReferenceAndPublishesCreatedEvent() {
        when(repository.findByReference(any())).thenReturn(Optional.empty());
        when(repository.save(any(CreditRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        CreditRequestResponse response = creditService.createRequest(
                "client-1",
                "Mohamed Saifi",
                new BigDecimal("120000"),
                48,
                CreditChannel.ANGULAR
        );

        assertThat(response.reference()).startsWith("CRD-");
        assertThat(response.statut()).isEqualTo(CreditStatus.EN_ATTENTE);
        assertThat(response.canal()).isEqualTo(CreditChannel.ANGULAR);
        assertThat(response.montant()).isEqualByComparingTo("120000.00");

        ArgumentCaptor<CreditDomainEvent> eventCaptor = ArgumentCaptor.forClass(CreditDomainEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue().topic()).isEqualTo("credit.created");
        assertThat(eventCaptor.getValue().payload().reference()).isEqualTo(response.reference());
        assertThat(eventCaptor.getValue().payload().eventId()).isNotBlank();
    }

    @Test
    void createRequestRejectsInvalidAmountOrDuration() {
        assertThatThrownBy(() -> creditService.createRequest("client-1", "Mohamed", new BigDecimal("500"), 12, CreditChannel.ANGULAR))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> creditService.createRequest("client-1", "Mohamed", new BigDecimal("10000"), 1, CreditChannel.TELEGRAM))
                .isInstanceOf(BusinessRuleException.class);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void findByReferenceBlocksAnotherClient() {
        CreditRequest existing = CreditRequest.builder()
                .reference("CRD-20261220-ABC123")
                .clientId("client-1")
                .clientName("Mohamed")
                .montant(new BigDecimal("50000"))
                .dureeMois(24)
                .canal(CreditChannel.ANGULAR)
                .statut(CreditStatus.EN_ATTENTE)
                .createdAt(Instant.now())
                .build();
        when(repository.findByReference("CRD-20261220-ABC123")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> creditService.findByReference("CRD-20261220-ABC123", "client-2", false))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(creditService.findByReference("CRD-20261220-ABC123", "advisor-1", true).reference())
                .isEqualTo("CRD-20261220-ABC123");
    }

    @Test
    void decidePersistsDecisionAndRejectsSecondDecision() {
        CreditRequest existing = CreditRequest.builder()
                .reference("CRD-20261220-XYZ789")
                .clientId("client-1")
                .clientName("Mohamed")
                .montant(new BigDecimal("80000"))
                .dureeMois(36)
                .canal(CreditChannel.TELEGRAM)
                .statut(CreditStatus.EN_ATTENTE)
                .createdAt(Instant.now().minusSeconds(120))
                .build();
        when(repository.findByReference("CRD-20261220-XYZ789")).thenReturn(Optional.of(existing));
        when(repository.save(any(CreditRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        CreditRequestResponse decided = creditService.decide(
                "CRD-20261220-XYZ789",
                new DecisionRequestDto(CreditStatus.ACCEPTEE, "Revenus stables"),
                "Karim El Amrani"
        );

        assertThat(decided.statut()).isEqualTo(CreditStatus.ACCEPTEE);
        assertThat(decided.motifDecision()).isEqualTo("Revenus stables");
        assertThat(decided.decidedBy()).isEqualTo("Karim El Amrani");
        assertThat(decided.decidedAt()).isNotNull();

        ArgumentCaptor<CreditDomainEvent> eventCaptor = ArgumentCaptor.forClass(CreditDomainEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue().topic()).isEqualTo("credit.decided");

        assertThatThrownBy(() -> creditService.decide(
                "CRD-20261220-XYZ789",
                new DecisionRequestDto(CreditStatus.REFUSEE, "Changement d'avis"),
                "Karim El Amrani"
        )).isInstanceOf(ConflictException.class);
    }

    @Test
    void dashboardAggregatesBothChannelsAndFiltersByPeriod() {
        Instant day1 = LocalDate.of(2026, 12, 10).atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant day2 = LocalDate.of(2026, 12, 20).atStartOfDay(ZoneOffset.UTC).toInstant();

        CreditRequest r1 = CreditRequest.builder()
                .reference("CRD-1").clientId("c1").clientName("A")
                .montant(new BigDecimal("10000")).dureeMois(12)
                .canal(CreditChannel.ANGULAR).statut(CreditStatus.ACCEPTEE)
                .createdAt(day2).decidedAt(day2.plusSeconds(120)).build();
        CreditRequest r2 = CreditRequest.builder()
                .reference("CRD-2").clientId("c1").clientName("A")
                .montant(new BigDecimal("20000")).dureeMois(24)
                .canal(CreditChannel.TELEGRAM).statut(CreditStatus.REFUSEE)
                .createdAt(day2).decidedAt(day2.plusSeconds(240)).build();
        CreditRequest r3 = CreditRequest.builder()
                .reference("CRD-3").clientId("c2").clientName("B")
                .montant(new BigDecimal("30000")).dureeMois(36)
                .canal(CreditChannel.ANGULAR).statut(CreditStatus.EN_ATTENTE)
                .createdAt(day2).build();
        CreditRequest old = CreditRequest.builder()
                .reference("CRD-OLD").clientId("c2").clientName("B")
                .montant(new BigDecimal("15000")).dureeMois(12)
                .canal(CreditChannel.TELEGRAM).statut(CreditStatus.ACCEPTEE)
                .createdAt(day1).decidedAt(day1.plusSeconds(600)).build();

        when(repository.findAll()).thenReturn(List.of(r1, r2, r3, old));

        DashboardResponse dashboard = creditService.dashboard(
                LocalDate.of(2026, 12, 15),
                LocalDate.of(2026, 12, 25)
        );

        assertThat(dashboard.total()).isEqualTo(3);
        assertThat(dashboard.enAttente()).isEqualTo(1);
        assertThat(dashboard.acceptees()).isEqualTo(1);
        assertThat(dashboard.refusees()).isEqualTo(1);
        assertThat(dashboard.angularCount()).isEqualTo(2);
        assertThat(dashboard.telegramCount()).isEqualTo(1);
        assertThat(dashboard.delaiMoyenSecondes()).isEqualTo(180.0);
        assertThat(dashboard.delaiMoyenMinutes()).isEqualTo(3.0);
    }
}
