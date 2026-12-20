package saifi.net.creditservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import saifi.net.creditservice.entities.TelegramLink;

import java.util.Optional;

public interface TelegramLinkRepository extends JpaRepository<TelegramLink, Long> {
    Optional<TelegramLink> findByClientId(String clientId);
    Optional<TelegramLink> findByTelegramUserId(String telegramUserId);
    void deleteByClientId(String clientId);
}
