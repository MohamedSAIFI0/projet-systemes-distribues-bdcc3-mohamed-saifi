package saifi.net.auditservice.controllers;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import saifi.net.auditservice.dto.AuditEntryResponse;
import saifi.net.auditservice.services.AuditService;

import java.util.List;

@RestController
@RequestMapping("/api/audit")
@PreAuthorize("hasRole('CONSEILLER')")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping
    public List<AuditEntryResponse> recent() {
        return auditService.findRecent();
    }

    @GetMapping("/{reference}")
    public List<AuditEntryResponse> byReference(@PathVariable String reference) {
        return auditService.findByReference(reference);
    }
}
