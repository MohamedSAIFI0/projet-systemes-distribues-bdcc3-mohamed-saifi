package saifi.net.creditservice.controllers;

import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import saifi.net.creditservice.dto.CreateCreditRequestDto;
import saifi.net.creditservice.dto.CreditRequestResponse;
import saifi.net.creditservice.dto.DashboardResponse;
import saifi.net.creditservice.dto.DecisionRequestDto;
import saifi.net.creditservice.entities.CreditChannel;
import saifi.net.creditservice.entities.CreditStatus;
import saifi.net.creditservice.security.JwtIdentity;
import saifi.net.creditservice.services.CreditService;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/credits")
public class CreditRestController {

    private final CreditService creditService;

    public CreditRestController(CreditService creditService) {
        this.creditService = creditService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CLIENT')")
    public CreditRequestResponse submit(@Valid @RequestBody CreateCreditRequestDto dto,
                                        Authentication authentication) {
        Jwt jwt = (Jwt) authentication.getPrincipal();
        return creditService.createRequest(
                JwtIdentity.clientId(jwt),
                JwtIdentity.displayName(jwt),
                dto.montant(),
                dto.dureeMois(),
                CreditChannel.ANGULAR
        );
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('CLIENT')")
    public List<CreditRequestResponse> myRequests(Authentication authentication) {
        Jwt jwt = (Jwt) authentication.getPrincipal();
        return creditService.findByClient(JwtIdentity.clientId(jwt));
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasRole('CONSEILLER')")
    public DashboardResponse dashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return creditService.dashboard(from, to);
    }

    @GetMapping
    @PreAuthorize("hasRole('CONSEILLER')")
    public List<CreditRequestResponse> listAll(
            @RequestParam(required = false) CreditStatus statut,
            @RequestParam(required = false) CreditChannel canal,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return creditService.findAll(statut, canal, from, to);
    }

    @GetMapping("/{reference}")
    @PreAuthorize("hasAnyRole('CLIENT', 'CONSEILLER')")
    public CreditRequestResponse getByReference(@PathVariable String reference,
                                                Authentication authentication) {
        Jwt jwt = (Jwt) authentication.getPrincipal();
        boolean isAdvisor = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_CONSEILLER".equals(a.getAuthority()));
        return creditService.findByReference(reference, JwtIdentity.clientId(jwt), isAdvisor);
    }

    @PostMapping("/{reference}/decision")
    @PreAuthorize("hasRole('CONSEILLER')")
    public CreditRequestResponse decide(@PathVariable String reference,
                                        @Valid @RequestBody DecisionRequestDto dto,
                                        Authentication authentication) {
        Jwt jwt = (Jwt) authentication.getPrincipal();
        return creditService.decide(reference, dto, JwtIdentity.displayName(jwt));
    }
}
