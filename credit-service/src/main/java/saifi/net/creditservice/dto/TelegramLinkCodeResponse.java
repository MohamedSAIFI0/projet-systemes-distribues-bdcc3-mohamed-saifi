package saifi.net.creditservice.dto;

import java.time.Instant;

public record TelegramLinkCodeResponse(
        String code,
        Instant expiresAt
) {
}
