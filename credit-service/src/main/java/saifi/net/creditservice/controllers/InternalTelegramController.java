package saifi.net.creditservice.controllers;

import org.springframework.web.bind.annotation.*;
import saifi.net.creditservice.dto.TelegramLinkCommandResult;
import saifi.net.creditservice.dto.TelegramLinkRequest;
import saifi.net.creditservice.dto.TelegramLinkStatusResponse;
import saifi.net.creditservice.services.TelegramLinkService;

@RestController
@RequestMapping("/internal/telegram")
public class InternalTelegramController {

    private final TelegramLinkService telegramLinkService;

    public InternalTelegramController(TelegramLinkService telegramLinkService) {
        this.telegramLinkService = telegramLinkService;
    }

    @GetMapping("/status/{telegramUserId}")
    public TelegramLinkStatusResponse status(@PathVariable String telegramUserId) {
        return telegramLinkService.getStatusByTelegramUserId(telegramUserId);
    }

    @PostMapping("/link")
    public TelegramLinkCommandResult link(@RequestBody TelegramLinkRequest request) {
        return telegramLinkService.linkTelegramAccount(
                request.code(),
                request.telegramUserId(),
                request.telegramUsername()
        );
    }
}
