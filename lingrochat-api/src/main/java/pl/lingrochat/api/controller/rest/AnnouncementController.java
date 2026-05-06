package pl.lingrochat.api.controller.rest;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import pl.lingrochat.api.dto.request.CreateAnnouncementRequest;
import pl.lingrochat.api.dto.request.UpdateAnnouncementRequest;
import pl.lingrochat.api.dto.response.AnnouncementResponse;
import pl.lingrochat.api.service.AnnouncementService;
import pl.lingrochat.core.entity.Announcement;
import pl.lingrochat.security.principal.UserPrincipal;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Kontroler dla ogłoszeń organizacji.
 * Tworzenie/edycja tylko dla adminów, odczyt dla wszystkich.
 */
@RestController
@RequestMapping("/api/announcements")
@RequiredArgsConstructor
public class AnnouncementController {

    private final AnnouncementService announcementService;

    /**
     * Pobiera aktywne ogłoszenia dla organizacji (dla wszystkich użytkowników).
     */
    @GetMapping
    public ResponseEntity<List<AnnouncementResponse>> getActiveAnnouncements(
            @AuthenticationPrincipal UserPrincipal principal) {

        List<Announcement> announcements = announcementService
                .getActiveAnnouncements(principal.getOrganizationId());

        List<AnnouncementResponse> response = announcements.stream()
                .map(AnnouncementResponse::from)
                .collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }

    /**
     * Pobiera wszystkie ogłoszenia (tylko admin).
     */
    @GetMapping("/all")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AnnouncementResponse>> getAllAnnouncements(
            @AuthenticationPrincipal UserPrincipal principal) {

        List<Announcement> announcements = announcementService
                .getAllAnnouncements(principal.getOrganizationId());

        List<AnnouncementResponse> response = announcements.stream()
                .map(AnnouncementResponse::from)
                .collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }

    /**
     * Pobiera pojedyncze ogłoszenie.
     */
    @GetMapping("/{id}")
    public ResponseEntity<AnnouncementResponse> getAnnouncement(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {

        Announcement announcement = announcementService
                .getAnnouncement(id, principal.getOrganizationId());

        return ResponseEntity.ok(AnnouncementResponse.from(announcement));
    }

    /**
     * Tworzy nowe ogłoszenie (tylko admin).
     */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AnnouncementResponse> createAnnouncement(
            @Valid @RequestBody CreateAnnouncementRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {

        Announcement announcement = announcementService.createAnnouncement(
                principal.getId(),
                principal.getOrganizationId(),
                request.getTitle(),
                request.getContent(),
                request.getPriority(),
                request.getExpiresAt()
        );

        return ResponseEntity.ok(AnnouncementResponse.from(announcement));
    }

    /**
     * Aktualizuje ogłoszenie (tylko admin).
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AnnouncementResponse> updateAnnouncement(
            @PathVariable Long id,
            @Valid @RequestBody UpdateAnnouncementRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {

        Announcement announcement = announcementService.updateAnnouncement(
                id,
                principal.getOrganizationId(),
                request.getTitle(),
                request.getContent(),
                request.getPriority(),
                request.getExpiresAt(),
                request.getActive()
        );

        return ResponseEntity.ok(AnnouncementResponse.from(announcement));
    }

    /**
     * Dezaktywuje ogłoszenie (tylko admin).
     */
    @PostMapping("/{id}/deactivate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AnnouncementResponse> deactivateAnnouncement(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {

        Announcement announcement = announcementService
                .deactivateAnnouncement(id, principal.getOrganizationId());

        return ResponseEntity.ok(AnnouncementResponse.from(announcement));
    }

    /**
     * Usuwa ogłoszenie (tylko admin).
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> deleteAnnouncement(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {

        announcementService.deleteAnnouncement(id, principal.getOrganizationId());
        return ResponseEntity.ok(Map.of("message", "Ogłoszenie usunięte"));
    }

    /**
     * Pobiera liczbę aktywnych ogłoszeń.
     */
    @GetMapping("/count")
    public ResponseEntity<Map<String, Long>> getAnnouncementCount(
            @AuthenticationPrincipal UserPrincipal principal) {

        long count = announcementService.countActiveAnnouncements(principal.getOrganizationId());
        return ResponseEntity.ok(Map.of("count", count));
    }
}
