package saifi.net.creditservice.services;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import saifi.net.creditservice.dto.TelegramLinkCodeResponse;
import saifi.net.creditservice.dto.TelegramLinkCommandResult;
import saifi.net.creditservice.dto.TelegramLinkStatusResponse;
import saifi.net.creditservice.entities.TelegramLink;
import saifi.net.creditservice.entities.TelegramLinkCode;
import saifi.net.creditservice.exceptions.BusinessRuleException;
import saifi.net.creditservice.repositories.TelegramLinkCodeRepository;
import saifi.net.creditservice.repositories.TelegramLinkRepository;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Service
public class TelegramLinkService {

    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final Duration CODE_TTL = Duration.ofMinutes(10);

    private final SecureRandom random = new SecureRandom();
    private final TelegramLinkRepository linkRepository;
    private final TelegramLinkCodeRepository codeRepository;

    public TelegramLinkService(TelegramLinkRepository linkRepository,
                               TelegramLinkCodeRepository codeRepository) {
        this.linkRepository = linkRepository;
        this.codeRepository = codeRepository;
    }

    @Transactional
    public TelegramLinkCodeResponse generateCode(String clientId, String clientName) {
        codeRepository.deleteByClientIdAndUsedFalse(clientId);

        Instant expiresAt = Instant.now().plus(CODE_TTL);
        String code = generateUniqueCode();
        TelegramLinkCode entity = TelegramLinkCode.builder()
                .code(code)
                .clientId(clientId)
                .clientName(clientName)
                .expiresAt(expiresAt)
                .used(false)
                .build();
        codeRepository.save(entity);
        return new TelegramLinkCodeResponse(code, expiresAt);
    }

    @Transactional(readOnly = true)
    public TelegramLinkStatusResponse getStatusByClientId(String clientId) {
        return linkRepository.findByClientId(clientId)
                .map(link -> new TelegramLinkStatusResponse(true, link.getTelegramUsername(), link.getLinkedAt(), link.getClientName()))
                .orElseGet(() -> codeRepository
                        .findFirstByClientIdAndUsedFalseAndExpiresAtAfterOrderByExpiresAtDesc(clientId, Instant.now())
                        .map(pending -> new TelegramLinkStatusResponse(false, null, null, null, pending.getCode(), pending.getExpiresAt()))
                        .orElse(new TelegramLinkStatusResponse(false, null, null, null)));
    }

    @Transactional(readOnly = true)
    public TelegramLinkStatusResponse getStatusByTelegramUserId(String telegramUserId) {
        if (telegramUserId == null || telegramUserId.isBlank()) {
            return new TelegramLinkStatusResponse(false, null, null, null);
        }
        return linkRepository.findByTelegramUserId(telegramUserId.trim())
                .map(link -> new TelegramLinkStatusResponse(true, link.getTelegramUsername(), link.getLinkedAt(), link.getClientName()))
                .orElse(new TelegramLinkStatusResponse(false, null, null, null));
    }

    @Transactional
    public void unlinkByClientId(String clientId) {
        linkRepository.deleteByClientId(clientId);
    }

    @Transactional
    public TelegramLinkCommandResult linkTelegramAccount(String rawCode, String telegramUserId, String telegramUsername) {
        if (rawCode == null || rawCode.isBlank() || telegramUserId == null || telegramUserId.isBlank()) {
            return new TelegramLinkCommandResult(false, "Code de liaison ou identifiant Telegram manquant.", null);
        }

        String normalizedCode = rawCode.trim().toUpperCase();
        Optional<TelegramLinkCode> codeOpt = codeRepository.findByCode(normalizedCode);
        if (codeOpt.isEmpty()) {
            return new TelegramLinkCommandResult(false, "Code de liaison invalide.", null);
        }

        TelegramLinkCode linkCode = codeOpt.get();
        if (linkCode.isUsed()) {
            return new TelegramLinkCommandResult(false, "Ce code de liaison a déjà été utilisé.", null);
        }
        if (linkCode.getExpiresAt().isBefore(Instant.now())) {
            return new TelegramLinkCommandResult(false, "Ce code de liaison a expiré. Générez un nouveau code depuis Angular.", null);
        }

        String cleanedUserId = telegramUserId.trim();
        linkRepository.findByTelegramUserId(cleanedUserId).ifPresent(linkRepository::delete);
        linkRepository.findByClientId(linkCode.getClientId()).ifPresent(linkRepository::delete);
        linkRepository.flush();

        TelegramLink link = TelegramLink.builder()
                .clientId(linkCode.getClientId())
                .clientName(linkCode.getClientName())
                .telegramUserId(cleanedUserId)
                .telegramUsername(telegramUsername != null ? telegramUsername.trim() : null)
                .linkedAt(Instant.now())
                .build();
        linkRepository.save(link);

        linkCode.setUsed(true);
        codeRepository.save(linkCode);

        return new TelegramLinkCommandResult(
                true,
                "Votre compte Telegram est maintenant associé au compte E-Bank de " + linkCode.getClientName() + ".",
                linkCode.getClientName()
        );
    }

    @Transactional(readOnly = true)
    public TelegramLink requireLinkedAccount(String telegramUserId) {
        if (telegramUserId == null || telegramUserId.isBlank()) {
            throw new BusinessRuleException("Identifiant Telegram manquant.");
        }
        return linkRepository.findByTelegramUserId(telegramUserId.trim())
                .orElseThrow(() -> new BusinessRuleException(
                        "Votre compte Telegram n'est pas encore associé à un compte E-Bank. Générez un code depuis votre espace Angular puis envoyez /link CODE."
                ));
    }

    private String generateUniqueCode() {
        for (int attempt = 0; attempt < 20; attempt++) {
            StringBuilder sb = new StringBuilder(8);
            for (int i = 0; i < 8; i++) {
                sb.append(CODE_CHARS.charAt(random.nextInt(CODE_CHARS.length())));
            }
            String candidate = sb.toString();
            if (codeRepository.findByCode(candidate).isEmpty()) {
                return candidate;
            }
        }
        throw new IllegalStateException("Impossible de générer un code de liaison unique");
    }
}
