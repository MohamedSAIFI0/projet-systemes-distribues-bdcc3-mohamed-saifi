package saifi.net.creditservice.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import saifi.net.creditservice.dto.CreditEvent;
import saifi.net.creditservice.dto.CreditRequestResponse;
import saifi.net.creditservice.dto.DashboardResponse;
import saifi.net.creditservice.dto.DecisionRequestDto;
import saifi.net.creditservice.entities.CreditChannel;
import saifi.net.creditservice.entities.CreditRequest;
import saifi.net.creditservice.entities.CreditStatus;
import saifi.net.creditservice.events.CreditDomainEvent;
import saifi.net.creditservice.exceptions.BusinessRuleException;
import saifi.net.creditservice.exceptions.ConflictException;
import saifi.net.creditservice.exceptions.ResourceNotFoundException;
import saifi.net.creditservice.repositories.CreditRequestRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
public class CreditService {

    private static final String REF_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final DateTimeFormatter REF_DATE = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);
    private static final BigDecimal MIN_AMOUNT = new BigDecimal("1000.00");
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("5000000.00");
    private static final int MIN_DURATION = 3;
    private static final int MAX_DURATION = 360;

    private final SecureRandom random = new SecureRandom();
    private final CreditRequestRepository repository;
    private final ApplicationEventPublisher eventPublisher;
    private final String createdTopic;
    private final String decidedTopic;

    public CreditService(CreditRequestRepository repository,
                         ApplicationEventPublisher eventPublisher,
                         @Value("${app.kafka.topics.credit-created}") String createdTopic,
                         @Value("${app.kafka.topics.credit-decided}") String decidedTopic) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
        this.createdTopic = createdTopic;
        this.decidedTopic = decidedTopic;
    }

    @Transactional
    public CreditRequestResponse createRequest(String clientId,
                                               String clientName,
                                               BigDecimal montant,
                                               Integer dureeMois,
                                               CreditChannel canal) {
        validateTerms(montant, dureeMois);

        Instant now = Instant.now();
        CreditRequest request = CreditRequest.builder()
                .reference(generateUniqueReference(now))
                .clientId(clientId)
                .clientName(clientName)
                .montant(montant.setScale(2, RoundingMode.HALF_UP))
                .dureeMois(dureeMois)
                .canal(canal)
                .statut(CreditStatus.EN_ATTENTE)
                .createdAt(now)
                .build();

        CreditRequest saved = repository.save(request);
        eventPublisher.publishEvent(new CreditDomainEvent(createdTopic, toEvent("CREDIT_CREATED", saved, now)));
        return CreditRequestResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<CreditRequestResponse> findByClient(String clientId) {
        return repository.findByClientIdOrderByCreatedAtDesc(clientId).stream()
                .map(CreditRequestResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public CreditRequestResponse findByReference(String reference, String requesterId, boolean isAdvisor) {
        CreditRequest request = repository.findByReference(reference)
                .orElseThrow(() -> new ResourceNotFoundException("Demande introuvable : " + reference));
        if (!isAdvisor && !request.getClientId().equals(requesterId)) {
            throw new AccessDeniedException("Vous ne pouvez consulter que vos propres demandes");
        }
        return CreditRequestResponse.from(request);
    }

    @Transactional(readOnly = true)
    public List<CreditRequestResponse> findAll(CreditStatus statut,
                                               CreditChannel canal,
                                               LocalDate from,
                                               LocalDate to) {
        return filterByPeriod(repository.findAllByOrderByCreatedAtDesc(), from, to).stream()
                .filter(r -> statut == null || r.getStatut() == statut)
                .filter(r -> canal == null || r.getCanal() == canal)
                .map(CreditRequestResponse::from)
                .toList();
    }

    @Transactional
    public CreditRequestResponse decide(String reference, DecisionRequestDto decision, String advisorName) {
        if (decision.statut() != CreditStatus.ACCEPTEE && decision.statut() != CreditStatus.REFUSEE) {
            throw new BusinessRuleException("La décision doit être ACCEPTEE ou REFUSEE");
        }

        CreditRequest request = repository.findByReference(reference)
                .orElseThrow(() -> new ResourceNotFoundException("Demande introuvable : " + reference));

        if (request.getStatut() != CreditStatus.EN_ATTENTE) {
            throw new ConflictException("Cette demande a déjà été traitée et conserve sa décision");
        }

        Instant now = Instant.now();
        request.setStatut(decision.statut());
        request.setMotifDecision(decision.motif().trim());
        request.setDecidedBy(advisorName);
        request.setDecidedAt(now);

        CreditRequest saved = repository.save(request);
        eventPublisher.publishEvent(new CreditDomainEvent(decidedTopic, toEvent("CREDIT_DECIDED", saved, now)));
        return CreditRequestResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public DashboardResponse dashboard(LocalDate from, LocalDate to) {
        List<CreditRequest> requests = filterByPeriod(repository.findAll(), from, to);

        long enAttente = requests.stream().filter(r -> r.getStatut() == CreditStatus.EN_ATTENTE).count();
        long acceptees = requests.stream().filter(r -> r.getStatut() == CreditStatus.ACCEPTEE).count();
        long refusees = requests.stream().filter(r -> r.getStatut() == CreditStatus.REFUSEE).count();
        long angularCount = requests.stream().filter(r -> r.getCanal() == CreditChannel.ANGULAR).count();
        long telegramCount = requests.stream().filter(r -> r.getCanal() == CreditChannel.TELEGRAM).count();

        double avgSeconds = requests.stream()
                .filter(r -> r.getStatut() != CreditStatus.EN_ATTENTE && r.getDecidedAt() != null)
                .mapToLong(r -> Math.max(0L, Duration.between(r.getCreatedAt(), r.getDecidedAt()).toSeconds()))
                .average()
                .orElse(0.0);

        double roundedSeconds = BigDecimal.valueOf(avgSeconds).setScale(2, RoundingMode.HALF_UP).doubleValue();
        double roundedMinutes = BigDecimal.valueOf(avgSeconds / 60.0).setScale(2, RoundingMode.HALF_UP).doubleValue();

        return new DashboardResponse(
                enAttente,
                acceptees,
                refusees,
                requests.size(),
                roundedSeconds,
                roundedMinutes,
                angularCount,
                telegramCount,
                from,
                to
        );
    }

    private void validateTerms(BigDecimal montant, Integer dureeMois) {
        if (montant == null || montant.compareTo(MIN_AMOUNT) < 0 || montant.compareTo(MAX_AMOUNT) > 0) {
            throw new BusinessRuleException("Le montant doit être compris entre 1 000 DH et 5 000 000 DH");
        }
        if (dureeMois == null || dureeMois < MIN_DURATION || dureeMois > MAX_DURATION) {
            throw new BusinessRuleException("La durée doit être comprise entre 3 et 360 mois");
        }
    }

    private List<CreditRequest> filterByPeriod(List<CreditRequest> source, LocalDate from, LocalDate to) {
        Instant start = from != null ? from.atStartOfDay(ZoneOffset.UTC).toInstant() : null;
        Instant end = to != null ? to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant() : null;
        return source.stream()
                .filter(r -> start == null || !r.getCreatedAt().isBefore(start))
                .filter(r -> end == null || r.getCreatedAt().isBefore(end))
                .toList();
    }

    private String generateUniqueReference(Instant timestamp) {
        String prefix = "CRD-" + REF_DATE.format(timestamp) + "-";
        for (int attempt = 0; attempt < 20; attempt++) {
            StringBuilder suffix = new StringBuilder(6);
            for (int i = 0; i < 6; i++) {
                suffix.append(REF_CHARS.charAt(random.nextInt(REF_CHARS.length())));
            }
            String candidate = prefix + suffix;
            if (repository.findByReference(candidate).isEmpty()) {
                return candidate;
            }
        }
        return prefix + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private CreditEvent toEvent(String eventType, CreditRequest entity, Instant occurredAt) {
        return new CreditEvent(
                UUID.randomUUID().toString(),
                eventType,
                occurredAt,
                entity.getReference(),
                entity.getClientId(),
                entity.getClientName(),
                entity.getMontant(),
                entity.getDureeMois(),
                entity.getCanal().name(),
                entity.getStatut().name(),
                entity.getMotifDecision(),
                entity.getDecidedBy(),
                entity.getCreatedAt(),
                entity.getDecidedAt()
        );
    }
}
