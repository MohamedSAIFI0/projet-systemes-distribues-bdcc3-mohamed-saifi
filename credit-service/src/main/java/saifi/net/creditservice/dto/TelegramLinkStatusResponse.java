package saifi.net.creditservice.dto;

import java.time.Instant;

public record TelegramLinkStatusResponse(
        boolean linked,
        String telegramUsername,
        Instant linkedAt,
        String clientName,
        String pendingCode,
        Instant pendingCodeExpiresAt
) {
    public TelegramLinkStatusResponse(boolean linked, String telegramUsername, Instant linkedAt, String clientName) {
        this(linked, telegramUsername, linkedAt, clientName, null, null);
    }
}
