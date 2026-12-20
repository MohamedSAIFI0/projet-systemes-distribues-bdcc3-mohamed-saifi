package saifi.net.creditservice.services;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Service;
import saifi.net.creditservice.dto.CreditRequestResponse;
import saifi.net.creditservice.dto.TelegramLinkCommandResult;
import saifi.net.creditservice.dto.TelegramLinkStatusResponse;
import saifi.net.creditservice.entities.CreditChannel;
import saifi.net.creditservice.entities.TelegramLink;
import saifi.net.creditservice.exceptions.BusinessRuleException;

import java.math.BigDecimal;

@Service
public class CreditMcpTools {

    private final CreditService creditService;
    private final TelegramLinkService telegramLinkService;

    public CreditMcpTools(CreditService creditService, TelegramLinkService telegramLinkService) {
        this.creditService = creditService;
        this.telegramLinkService = telegramLinkService;
    }

    @McpTool(description = "Vérifie si un identifiant utilisateur Telegram est déjà associé à un compte client E-Bank.")
    public TelegramLinkStatusResponse getTelegramLinkStatus(
            @McpToolParam(description = "Identifiant numérique Telegram de l'utilisateur") String telegramUserId) {
        return telegramLinkService.getStatusByTelegramUserId(telegramUserId);
    }

    @McpTool(description = "Associe un compte Telegram à un compte E-Bank à l'aide du code temporaire généré depuis l'espace client Angular.")
    public TelegramLinkCommandResult linkTelegramAccount(
            @McpToolParam(description = "Code temporaire à 8 caractères généré depuis Angular") String code,
            @McpToolParam(description = "Identifiant numérique Telegram de l'utilisateur") String telegramUserId,
            @McpToolParam(description = "Nom d'utilisateur Telegram sans ou avec @") String telegramUsername) {
        return telegramLinkService.linkTelegramAccount(code, telegramUserId, telegramUsername);
    }

    @McpTool(description = "Enregistre une demande de crédit depuis Telegram uniquement après récapitulatif et confirmation explicite du client (confirmed=true).")
    public CreditRequestResponse submitCreditRequestFromTelegram(
            @McpToolParam(description = "Identifiant numérique Telegram vérifié du client") String telegramUserId,
            @McpToolParam(description = "Montant demandé en DH (entre 1000 et 5000000)") BigDecimal montant,
            @McpToolParam(description = "Durée souhaitée en mois (entre 3 et 360)") Integer dureeMois,
            @McpToolParam(description = "Doit être true uniquement après confirmation explicite du client") boolean confirmed) {
        if (!confirmed) {
            throw new BusinessRuleException("La demande de crédit ne peut pas être enregistrée sans confirmation explicite du client.");
        }
        TelegramLink link = telegramLinkService.requireLinkedAccount(telegramUserId);
        return creditService.createRequest(
                link.getClientId(),
                link.getClientName(),
                montant,
                dureeMois,
                CreditChannel.TELEGRAM
        );
    }
}
