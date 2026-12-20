package saifi.net.creditservice.services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import saifi.net.creditservice.dto.TelegramLinkCommandResult;
import saifi.net.creditservice.entities.TelegramLink;
import saifi.net.creditservice.entities.TelegramLinkCode;
import saifi.net.creditservice.exceptions.BusinessRuleException;
import saifi.net.creditservice.repositories.TelegramLinkCodeRepository;
import saifi.net.creditservice.repositories.TelegramLinkRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TelegramLinkServiceTest {

    @Mock
    private TelegramLinkRepository linkRepository;

    @Mock
    private TelegramLinkCodeRepository codeRepository;

    @Mock
    private CreditService creditService;

    private TelegramLinkService service;

    @BeforeEach
    void setUp() {
        service = new TelegramLinkService(linkRepository, codeRepository);
    }

    @Test
    void linkTelegramAccountConsumesValidCode() {
        TelegramLinkCode code = TelegramLinkCode.builder()
                .code("ABCD2345")
                .clientId("client-1")
                .clientName("Mohamed Saifi")
                .expiresAt(Instant.now().plusSeconds(300))
                .used(false)
                .build();
        when(codeRepository.findByCode("ABCD2345")).thenReturn(Optional.of(code));
        when(linkRepository.findByTelegramUserId("999")).thenReturn(Optional.empty());
        when(linkRepository.findByClientId("client-1")).thenReturn(Optional.empty());

        TelegramLinkCommandResult result = service.linkTelegramAccount("abcd2345", "999", "msaifi");

        assertThat(result.success()).isTrue();
        assertThat(code.isUsed()).isTrue();
        verify(linkRepository).save(any(TelegramLink.class));
        verify(codeRepository).save(code);
    }

    @Test
    void linkTelegramAccountRejectsExpiredCode() {
        TelegramLinkCode code = TelegramLinkCode.builder()
                .code("OLD12345")
                .clientId("client-1")
                .clientName("Mohamed Saifi")
                .expiresAt(Instant.now().minusSeconds(10))
                .used(false)
                .build();
        when(codeRepository.findByCode("OLD12345")).thenReturn(Optional.of(code));

        TelegramLinkCommandResult result = service.linkTelegramAccount("OLD12345", "999", "msaifi");

        assertThat(result.success()).isFalse();
    }

    @Test
    void mcpSubmitRejectsUnconfirmedRequest() {
        CreditMcpTools tools = new CreditMcpTools(creditService, service);
        assertThatThrownBy(() -> tools.submitCreditRequestFromTelegram("999", new BigDecimal("25000"), 24, false))
                .isInstanceOf(BusinessRuleException.class);
    }
}
