package saifi.net.ebankbot.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import saifi.net.ebankbot.agents.EbankAgent;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;

@Service
public class TelegramBotService {

    private static final Logger log = LoggerFactory.getLogger(TelegramBotService.class);

    private final boolean enabled;
    private final String token;
    private final EbankAgent ebankAgent;
    private final CreditLinkClient creditLinkClient;
    private final ObjectMapper objectMapper;
    private final RestClient telegramClient;
    private long lastUpdateId = 0;

    public TelegramBotService(@Value("${telegram.bot.enabled:false}") boolean enabled,
                              @Value("${telegram.bot.token:}") String token,
                              EbankAgent ebankAgent,
                              CreditLinkClient creditLinkClient,
                              ObjectMapper objectMapper) {
        this.enabled = enabled;
        this.token = token;
        this.ebankAgent = ebankAgent;
        this.creditLinkClient = creditLinkClient;
        this.objectMapper = objectMapper;
        this.telegramClient = RestClient.builder()
                .baseUrl("https://api.telegram.org")
                .build();
    }

    @Scheduled(fixedDelayString = "${telegram.bot.poll-delay-ms:1500}")
    public void pollUpdates() {
        if (!enabled || token == null || token.isBlank()) {
            return;
        }
        try {
            String raw = telegramClient.get()
                    .uri("/bot{token}/getUpdates?offset={offset}&timeout=0", token, lastUpdateId + 1)
                    .retrieve()
                    .body(String.class);
            if (raw == null || raw.isBlank()) {
                return;
            }
            JsonNode root = objectMapper.readTree(raw);
            if (!root.path("ok").asBoolean(false)) {
                return;
            }
            for (JsonNode update : root.path("result")) {
                lastUpdateId = Math.max(lastUpdateId, update.path("update_id").asLong());
                processMessage(update.path("message"));
            }
        } catch (Exception ex) {
            log.warn("Unable to poll Telegram updates: {}", ex.getMessage());
        }
    }

    private void processMessage(JsonNode message) {
        if (message.isMissingNode() || !message.has("text")) {
            return;
        }
        String chatId = message.path("chat").path("id").asString();
        String userId = message.path("from").path("id").asString();
        String username = message.path("from").path("username").asString("");
        String text = message.path("text").asString("").trim();
        if (chatId.isBlank() || userId.isBlank() || text.isBlank()) {
            return;
        }

        String conversationId = "tg-" + chatId;
        String reply = handleIncomingText(text, conversationId, userId, username);
        sendMessage(chatId, reply);
    }

    String handleIncomingText(String text, String conversationId, String userId, String username) {
        String lower = text.toLowerCase();
        if (lower.startsWith("/start")) {
            return buildWelcomeMessage(userId);
        }
        if (lower.startsWith("/link")) {
            String[] parts = text.split("\\s+");
            if (parts.length < 2 || parts[1].isBlank()) {
                return "Utilisez la commande : /link VOTRE_CODE (généré depuis votre espace client Angular).";
            }
            try {
                CreditLinkClient.TelegramLinkResult result = creditLinkClient.link(parts[1].trim(), userId, username);
                return result != null ? result.message() : "Réponse inattendue du service de crédit.";
            } catch (Exception ex) {
                log.error("Error linking Telegram user {}", userId, ex);
                return "Le service de crédit est temporairement indisponible. Réessayez dans un instant.";
            }
        }
        if (lower.equals("/annuler") || lower.equals("/cancel")) {
            ebankAgent.resetConversation(conversationId);
            return "Opération annulée. Aucune demande de crédit n'a été créée.";
        }
        try {
            return ebankAgent.chat(text, conversationId, userId);
        } catch (Exception ex) {
            log.error("Error processing Telegram message for user {}", userId, ex);
            return "Une erreur est survenue lors du traitement de votre demande. Aucune demande n'a été enregistrée.";
        }
    }

    private String buildWelcomeMessage(String userId) {
        try {
            CreditLinkClient.TelegramLinkStatus status = creditLinkClient.status(userId);
            if (status != null && status.linked()) {
                return "Bonjour " + status.clientName() + ". Votre compte Telegram est associé à E-Bank. "
                        + "Vous pouvez déposer une demande de crédit en indiquant le montant et la durée souhaités.";
            }
        } catch (Exception ex) {
            log.warn("Could not check Telegram link status for {}: {}", userId, ex.getMessage());
        }
        return "Bienvenue sur E-Bank Bot. Pour déposer une demande de crédit, associez d'abord votre compte "
                + "en générant un code dans votre espace client Angular puis envoyez : /link VOTRE_CODE";
    }

    private void sendMessage(String chatId, String text) {
        try {
            telegramClient.post()
                    .uri("/bot{token}/sendMessage", token)
                    .body(Map.of("chat_id", chatId, "text", text))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ex) {
            log.error("Failed to send Telegram reply to chat {}: {}", chatId, ex.getMessage());
        }
    }
}
