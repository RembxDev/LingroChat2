package pl.lingrochat.api.controller.websocket;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;
import pl.lingrochat.api.dto.request.AgentTypingRequest;
import pl.lingrochat.api.dto.request.CustomerTypingRequest;
import pl.lingrochat.api.dto.response.TypingStatusResponse;
import pl.lingrochat.core.entity.ChatSession;
import pl.lingrochat.core.port.ChatSessionCache;
import pl.lingrochat.core.port.ChatSessionRepository;
import pl.lingrochat.infra.redis.service.RedisTypingService;

@Controller
@RequiredArgsConstructor
@Slf4j
public class ChatWebSocketController {

    private final ChatSessionCache chatSessionCache;
    private final ChatSessionRepository chatSessionRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final RedisTypingService typingService;

    /**
     * Obsługa typing od klienta (widget) - agent widzi podgląd tekstu na żywo
     */
    @MessageMapping("/chat/{chatSessionId}/customer-typing")
    public void handleCustomerTyping(
            @DestinationVariable Long chatSessionId,
            @Payload CustomerTypingRequest request) {

        log.info("Customer typing in session {}: {}",
                chatSessionId,
                request.getText() != null && !request.getText().isEmpty()
                    ? request.getText().substring(0, Math.min(20, request.getText().length())) + "..."
                    : "stopped");

        // Najpierw próbuj z cache Redis
        var sessionOpt = chatSessionCache.getActiveSession(chatSessionId);

        String customerName = "Gość";
        Long organizationId = null;

        if (sessionOpt.isPresent()) {
            var session = sessionOpt.get();
            customerName = session.customerDisplayName();
            organizationId = session.organizationId();
        } else {
            // Fallback do bazy danych
            log.info("Session {} not in cache, checking database", chatSessionId);
            var dbSessionOpt = chatSessionRepository.findByIdWithDetails(chatSessionId);
            if (dbSessionOpt.isPresent()) {
                ChatSession dbSession = dbSessionOpt.get();
                customerName = dbSession.getCustomer().getDisplayName();
                organizationId = dbSession.getOrganization().getId();
                log.info("Found session {} in database, orgId={}", chatSessionId, organizationId);
            } else {
                log.warn("Session {} not found in cache or database", chatSessionId);
                return;
            }
        }

        // Zapisz typing w Redis z krótkim TTL (5s) - auto-expire
        typingService.setCustomerTyping(chatSessionId, customerName, request.getText());

        // Wyślij podgląd do agentów (dashboard)
        TypingStatusResponse response = TypingStatusResponse.builder()
                .chatSessionId(chatSessionId)
                .senderType("CUSTOMER")
                .senderName(customerName)
                .typing(request.getText() != null && !request.getText().isEmpty())
                .typingPreview(request.getText())
                .build();

        log.info("Sending customer typing to /topic/organization.{}.typing", organizationId);
        messagingTemplate.convertAndSend(
                "/topic/organization." + organizationId + ".typing",
                response);
    }

    /**
     * Obsługa typing od agenta (dashboard) - klient widzi tylko "Agent pisze..."
     */
    @MessageMapping("/chat/{chatSessionId}/agent-typing")
    public void handleAgentTyping(
            @DestinationVariable Long chatSessionId,
            @Payload AgentTypingRequest request) {

        log.info("Agent typing in session {}: {}", chatSessionId, request.isTyping());

        // Najpierw próbuj z cache Redis
        var sessionOpt = chatSessionCache.getActiveSession(chatSessionId);

        String agentName = "Agent";
        Long agentId = null;

        if (sessionOpt.isPresent()) {
            var session = sessionOpt.get();
            agentName = session.assignedAgentName() != null ? session.assignedAgentName() : "Agent";
            agentId = session.assignedAgentId();
        } else {
            // Fallback do bazy danych
            log.info("Session {} not in cache, checking database for agent name", chatSessionId);
            var dbSessionOpt = chatSessionRepository.findByIdWithDetails(chatSessionId);
            if (dbSessionOpt.isPresent()) {
                ChatSession dbSession = dbSessionOpt.get();
                if (dbSession.getAssignedAgent() != null) {
                    agentName = dbSession.getAssignedAgent().getFullName();
                    agentId = dbSession.getAssignedAgent().getId();
                }
                log.info("Found session {} in database, agent={}", chatSessionId, agentName);
            } else {
                log.warn("Session {} not found in database either", chatSessionId);
            }
        }

        // Zapisz typing w Redis z krótkim TTL (5s) - auto-expire
        typingService.setAgentTyping(chatSessionId, agentId, agentName, request.isTyping());

        // Wyślij status do klienta (widget) - BEZ podglądu tekstu
        TypingStatusResponse response = TypingStatusResponse.builder()
                .chatSessionId(chatSessionId)
                .senderType("AGENT")
                .senderName(agentName)
                .typing(request.isTyping())
                .typingPreview(null)
                .build();

        log.info("Sending agent typing to /topic/chat.{}.typing", chatSessionId);
        messagingTemplate.convertAndSend(
                "/topic/chat." + chatSessionId + ".typing",
                response);
    }
}
