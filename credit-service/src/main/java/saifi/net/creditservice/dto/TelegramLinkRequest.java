package saifi.net.creditservice.dto;

public record TelegramLinkRequest(
        String code,
        String telegramUserId,
        String telegramUsername
) {
}
