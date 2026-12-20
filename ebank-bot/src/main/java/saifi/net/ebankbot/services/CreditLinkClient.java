package saifi.net.ebankbot.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Service
public class CreditLinkClient {

    private final RestClient restClient;

    public CreditLinkClient(@Value("${app.credit-service.url}") String creditServiceUrl,
                            @Value("${app.mcp.api-key}") String mcpApiKey) {
        this.restClient = RestClient.builder()
                .baseUrl(creditServiceUrl)
                .defaultHeader("X-MCP-API-KEY", mcpApiKey)
                .build();
    }

    public TelegramLinkStatus status(String telegramUserId) {
        return restClient.get()
                .uri("/internal/telegram/status/{telegramUserId}", telegramUserId)
                .retrieve()
                .body(TelegramLinkStatus.class);
    }

    public TelegramLinkResult link(String code, String telegramUserId, String telegramUsername) {
        return restClient.post()
                .uri("/internal/telegram/link")
                .body(Map.of(
                        "code", code,
                        "telegramUserId", telegramUserId,
                        "telegramUsername", telegramUsername != null ? telegramUsername : ""
                ))
                .retrieve()
                .body(TelegramLinkResult.class);
    }

    public record TelegramLinkStatus(boolean linked, String telegramUsername, String linkedAt, String clientName) {
    }

    public record TelegramLinkResult(boolean success, String message, String clientName) {
    }
}
