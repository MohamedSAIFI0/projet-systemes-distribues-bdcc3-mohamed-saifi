package saifi.net.creditservice.dto;

import java.time.Instant;

public record TelegramLinkStatusResponse(
        boolean linked,
        String telegramUsername,
        Instant linkedAt,
        String clientName
) {
}
