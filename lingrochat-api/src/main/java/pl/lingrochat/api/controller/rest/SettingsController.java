package pl.lingrochat.api.controller.rest;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import pl.lingrochat.api.dto.request.UpdateSettingsRequest;
import pl.lingrochat.api.dto.response.SettingsResponse;
import pl.lingrochat.core.entity.Organization;
import pl.lingrochat.core.exception.ResourceNotFoundException;
import pl.lingrochat.core.port.OrganizationRepository;
import pl.lingrochat.security.principal.UserPrincipal;

@RestController
@RequestMapping("/api/settings")
@RequiredArgsConstructor
public class SettingsController {

    private final OrganizationRepository organizationRepository;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SettingsResponse> getSettings(
            @AuthenticationPrincipal UserPrincipal principal) {

        Organization org = organizationRepository.findById(principal.getOrganizationId())
                .orElseThrow(() -> new ResourceNotFoundException("Organizacja", principal.getOrganizationId()));

        return ResponseEntity.ok(SettingsResponse.builder()
                .widgetColor(org.getWidgetColor())
                .welcomeMessage(org.getWelcomeMessage())
                .organizationName(org.getName())
                .domain(org.getDomain())
                .build());
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SettingsResponse> updateSettings(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody UpdateSettingsRequest request) {

        Organization org = organizationRepository.findById(principal.getOrganizationId())
                .orElseThrow(() -> new ResourceNotFoundException("Organizacja", principal.getOrganizationId()));

        if (request.getWidgetColor() != null) {
            org.setWidgetColor(request.getWidgetColor());
        }
        if (request.getWelcomeMessage() != null) {
            org.setWelcomeMessage(request.getWelcomeMessage());
        }

        org = organizationRepository.save(org);

        return ResponseEntity.ok(SettingsResponse.builder()
                .widgetColor(org.getWidgetColor())
                .welcomeMessage(org.getWelcomeMessage())
                .organizationName(org.getName())
                .domain(org.getDomain())
                .build());
    }
}
