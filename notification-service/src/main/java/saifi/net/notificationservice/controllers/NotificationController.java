package saifi.net.notificationservice.controllers;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import saifi.net.notificationservice.dto.NotificationResponse;
import saifi.net.notificationservice.services.NotificationService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@PreAuthorize("hasRole('CLIENT')")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/me")
    public List<NotificationResponse> myNotifications(Authentication authentication) {
        Jwt jwt = (Jwt) authentication.getPrincipal();
        return notificationService.findByClient(jwt.getSubject());
    }

    @GetMapping("/me/unread-count")
    public Map<String, Long> unreadCount(Authentication authentication) {
        Jwt jwt = (Jwt) authentication.getPrincipal();
        return Map.of("unreadCount", notificationService.countUnreadByClient(jwt.getSubject()));
    }

    @PatchMapping("/{id}/read")
    public NotificationResponse markAsRead(@PathVariable Long id, Authentication authentication) {
        Jwt jwt = (Jwt) authentication.getPrincipal();
        return notificationService.markAsRead(id, jwt.getSubject());
    }
}
