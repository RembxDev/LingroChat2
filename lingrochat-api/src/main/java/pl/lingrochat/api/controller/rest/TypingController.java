package pl.lingrochat.api.controller.rest;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import pl.lingrochat.api.dto.request.AgentTypingRequest;
import pl.lingrochat.api.dto.request.CustomerTypingRequest;
import pl.lingrochat.api.dto.response.TypingStatusResponse;
import pl.lingrochat.core.port.ChatSessionCache;
import pl.lingrochat.core.service.TypingIndicatorService;
import pl.lingrochat.security.principal.UserPrincipal;

/**
 * REST Controller dla wskaźników pisania
 * Używany jako fallback gdy WebSocket nie jest dostępny
 */
@RestController
@RequestMapping("/api/typing")
@RequiredArgsConstructor
public class TypingController {

    private final TypingIndicatorService typingIndicatorService;
    private final ChatSessionCache chatSessionCache;

    /**
     * Klient wysyła podgląd tekstu - agent widzi na żywo
     */
    @PostMapping("/customer")
    public ResponseEntity<Void> customerTyping(
            @RequestBody CustomerTypingRequest request) {

        chatSessionCache.getActiveSession(request.getChatSessionId()).ifPresent(session -> {
            typingIndicatorService.customerTyping(
                    request.getChatSessionId(),
                    request.getText(),
                    session.organizationId());
        });

        return ResponseEntity.ok().build();
    }

    /**
     * Agent wysyła status pisania - klient widzi tylko "Agent pisze..."
     */
    @PostMapping("/agent")
    public ResponseEntity<Void> agentTyping(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody AgentTypingRequest request) {

        typingIndicatorService.agentTyping(
                request.getChatSessionId(),
                principal.getId(),
                request.isTyping(),
                principal.getOrganizationId());

        return ResponseEntity.ok().build();
    }

    /**
     * Pobierz aktualny status pisania dla czatu
     */
    @GetMapping("/{chatSessionId}")
    public ResponseEntity<TypingStatusResponse> getTypingStatus(
            @PathVariable Long chatSessionId) {

        return chatSessionCache.getActiveSession(chatSessionId)
                .map(session -> ResponseEntity.ok(TypingStatusResponse.builder()
                        .chatSessionId(chatSessionId)
                        .typing(session.customerTyping() || session.agentTyping())
                        .senderType(session.customerTyping() ? "CUSTOMER" : (session.agentTyping() ? "AGENT" : null))
                        .typingPreview(session.customerTypingPreview())
                        .build()))
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Pobierz podgląd tekstu klienta (tylko dla agentów)
     */
    @GetMapping("/{chatSessionId}/preview")
    public ResponseEntity<TypingStatusResponse> getCustomerTypingPreview(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long chatSessionId) {

        String preview = typingIndicatorService.getCustomerTypingPreview(chatSessionId);

        return ResponseEntity.ok(TypingStatusResponse.builder()
                .chatSessionId(chatSessionId)
                .senderType("CUSTOMER")
                .typing(preview != null && !preview.isEmpty())
                .typingPreview(preview)
                .build());
    }
}
