package saifi.net.creditservice.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import saifi.net.creditservice.dto.TelegramLinkCodeResponse;
import saifi.net.creditservice.dto.TelegramLinkStatusResponse;
import saifi.net.creditservice.security.JwtIdentity;
import saifi.net.creditservice.services.TelegramLinkService;

@RestController
@RequestMapping("/api/credits/telegram")
@PreAuthorize("hasRole('CLIENT')")
public class TelegramLinkController {

    private final TelegramLinkService telegramLinkService;

    public TelegramLinkController(TelegramLinkService telegramLinkService) {
        this.telegramLinkService = telegramLinkService;
    }

    @PostMapping("/link-code")
    @ResponseStatus(HttpStatus.CREATED)
    public TelegramLinkCodeResponse generateCode(Authentication authentication) {
        Jwt jwt = (Jwt) authentication.getPrincipal();
        return telegramLinkService.generateCode(JwtIdentity.clientId(jwt), JwtIdentity.displayName(jwt));
    }

    @GetMapping("/link-status")
    public TelegramLinkStatusResponse status(Authentication authentication) {
        Jwt jwt = (Jwt) authentication.getPrincipal();
        return telegramLinkService.getStatusByClientId(JwtIdentity.clientId(jwt));
    }

    @DeleteMapping("/link")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlink(Authentication authentication) {
        Jwt jwt = (Jwt) authentication.getPrincipal();
        telegramLinkService.unlinkByClientId(JwtIdentity.clientId(jwt));
    }
}
