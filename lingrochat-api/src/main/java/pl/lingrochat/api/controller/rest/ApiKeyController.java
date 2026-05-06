package pl.lingrochat.api.controller.rest;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import pl.lingrochat.api.dto.request.CreateApiKeyRequest;
import pl.lingrochat.api.dto.response.ApiKeyResponse;
import pl.lingrochat.core.entity.ApiKey;
import pl.lingrochat.core.service.ApiKeyService;
import pl.lingrochat.security.principal.UserPrincipal;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/api-keys")
@RequiredArgsConstructor
public class ApiKeyController {

    private final ApiKeyService apiKeyService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ApiKeyResponse>> getApiKeys(
            @AuthenticationPrincipal UserPrincipal principal) {

        List<ApiKeyResponse> keys = apiKeyService.getApiKeysByOrganization(principal.getOrganizationId())
                .stream()
                .map(key -> mapToResponse(key, false))
                .collect(Collectors.toList());
        return ResponseEntity.ok(keys);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiKeyResponse> createApiKey(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateApiKeyRequest request) {

        ApiKey apiKey = apiKeyService.createApiKey(
                principal.getOrganizationId(),
                request.getName(),
                request.getAllowedDomain()
        );
        return ResponseEntity.ok(mapToResponse(apiKey, true));
    }

    @DeleteMapping("/{keyId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deactivateApiKey(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long keyId) {

        apiKeyService.deactivateApiKey(keyId, principal.getOrganizationId());
        return ResponseEntity.ok().build();
    }

    private ApiKeyResponse mapToResponse(ApiKey apiKey, boolean includeFullKey) {
        return ApiKeyResponse.builder()
                .id(apiKey.getId())
                .name(apiKey.getName())
                .keyValue(includeFullKey ? apiKey.getKeyValue() : null)
                .keyPreview(apiKeyService.getKeyPreview(apiKey.getKeyValue()))
                .allowedDomain(apiKey.getAllowedDomain())
                .isActive(apiKey.getIsActive())
                .createdAt(apiKey.getCreatedAt())
                .expiresAt(apiKey.getExpiresAt())
                .lastUsedAt(apiKey.getLastUsedAt())
                .build();
    }
}
