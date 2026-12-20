package saifi.net.ebankbot.controllers;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import saifi.net.ebankbot.agents.EbankAgent;

@RestController
public class EbankChatbotController {
    private final EbankAgent ebankAgent;

    public EbankChatbotController(EbankAgent ebankAgent) {
        this.ebankAgent = ebankAgent;
    }

    @GetMapping("/chat")
    public String chat(@RequestParam(name = "query", defaultValue = "Bonjour") String query,
                       @RequestParam(name = "conversationId", defaultValue = "default") String conversationId,
                       @RequestParam(name = "telegramUserId", required = false) String telegramUserId) {
        return ebankAgent.chat(query, conversationId, telegramUserId);
    }
}
