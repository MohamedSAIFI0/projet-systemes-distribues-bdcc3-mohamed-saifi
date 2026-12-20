package saifi.net.ebankbot.agents;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class EbankAgent {

    private final ChatClient chatClient;
    private final ChatMemory chatMemory;

    public EbankAgent(ChatClient.Builder chatClient,
                      ToolCallbackProvider tools,
                      ChatMemory chatMemory) {
        this.chatMemory = chatMemory;
        this.chatClient = chatClient
                .defaultSystem("""
                        Vous êtes l'assistant bancaire E-Bank. Répondez en français de façon claire et concise.
                        Vous pouvez répondre aux questions sur les clients, les comptes bancaires et accompagner le client dans une demande de crédit.

                        Règles obligatoires pour toute demande de crédit depuis Telegram :
                        1. Vérifiez d'abord si le compte Telegram est associé via l'outil getTelegramLinkStatus en utilisant exactement le telegramUserId fourni dans le contexte.
                        2. Si le compte n'est pas associé, invitez le client à se connecter à son espace Angular, générer un code de liaison Telegram et envoyer /link CODE. Ne créez aucune demande.
                        3. Recueillez le montant souhaité en DH (entre 1 000 et 5 000 000 DH) et la durée en mois (entre 3 et 360 mois).
                        4. Une fois le montant et la durée connus, présentez un récapitulatif clair et demandez une confirmation explicite du client (par exemple : répondez OUI ou CONFIRMER pour valider, ou NON / /annuler pour abandonner).
                        5. N'appelez JAMAIS l'outil submitCreditRequestFromTelegram avant que le client ait explicitement confirmé le récapitulatif dans un message suivant.
                        6. Après confirmation explicite, appelez submitCreditRequestFromTelegram avec telegramUserId, montant, dureeMois et confirmed=true, puis renvoyez la référence générée (CRD-...).
                        7. Si le client annule ou interrompt la conversation avant confirmation, ne créez aucune demande.

                        Si vous n'avez pas l'information demandée dans le contexte ou les outils, répondez honnêtement que vous ne savez pas.
                        """)
                .defaultOptions(OpenAiChatOptions.builder()
                        .extraBody(Map.of("include_reasoning", false)))
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .defaultTools(tools)
                .build();
    }

    public String chat(String query, String conversationId) {
        return chat(query, conversationId, null);
    }

    public String chat(String query, String conversationId, String telegramUserId) {
        String userPrompt = (telegramUserId != null && !telegramUserId.isBlank())
                ? "[telegramUserId=" + telegramUserId + "]\n" + query
                : query;
        return chatClient.prompt()
                .user(userPrompt)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call()
                .content();
    }

    public void resetConversation(String conversationId) {
        chatMemory.clear(conversationId);
    }
}
