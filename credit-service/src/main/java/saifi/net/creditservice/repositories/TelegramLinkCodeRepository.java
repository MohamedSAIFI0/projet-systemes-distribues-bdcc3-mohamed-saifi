package saifi.net.creditservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import saifi.net.creditservice.entities.TelegramLinkCode;

import java.time.Instant;
import java.util.Optional;

public interface TelegramLinkCodeRepository extends JpaRepository<TelegramLinkCode, Long> {
    Optional<TelegramLinkCode> findByCode(String code);
    void deleteByClientIdAndUsedFalse(String clientId);
    Optional<TelegramLinkCode> findFirstByClientIdAndUsedFalseAndExpiresAtAfterOrderByExpiresAtDesc(String clientId, Instant now);
}
