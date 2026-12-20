package saifi.net.ebankbot.services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import saifi.net.ebankbot.agents.EbankAgent;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TelegramBotServiceTest {

    @Mock
    private EbankAgent ebankAgent;

    @Mock
    private CreditLinkClient creditLinkClient;

    private TelegramBotService service;

    @BeforeEach
    void setUp() {
        service = new TelegramBotService(false, "", ebankAgent, creditLinkClient, new ObjectMapper());
    }

    @Test
    void linkCommandDelegatesToCreditService() {
        when(creditLinkClient.link("ABCD2345", "12345", "mohamed"))
                .thenReturn(new CreditLinkClient.TelegramLinkResult(true, "Compte associé.", "Mohamed Saifi"));

        String reply = service.handleIncomingText("/link ABCD2345", "tg-12345", "12345", "mohamed");

        assertThat(reply).isEqualTo("Compte associé.");
        verifyNoInteractions(ebankAgent);
    }

    @Test
    void cancelCommandResetsConversationWithoutCallingAgentChat() {
        String reply = service.handleIncomingText("/annuler", "tg-12345", "12345", "mohamed");

        assertThat(reply).contains("Aucune demande");
        verify(ebankAgent).resetConversation("tg-12345");
        verify(ebankAgent, never()).chat(any(), any(), any());
    }

    @Test
    void regularMessageForwardsVerifiedTelegramUserIdToAgent() {
        when(ebankAgent.chat("Je veux un crédit de 50000 DH", "tg-12345", "12345"))
                .thenReturn("Sur quelle durée ?");

        String reply = service.handleIncomingText("Je veux un crédit de 50000 DH", "tg-12345", "12345", "mohamed");

        assertThat(reply).isEqualTo("Sur quelle durée ?");
    }
}
