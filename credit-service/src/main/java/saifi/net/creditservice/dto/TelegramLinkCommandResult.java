package saifi.net.creditservice.dto;

public record TelegramLinkCommandResult(
        boolean success,
        String message,
        String clientName
) {
}
