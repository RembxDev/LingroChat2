package pl.lingrochat.core.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import pl.lingrochat.core.entity.enums.MessageType;
import pl.lingrochat.core.entity.enums.SenderType;
import pl.lingrochat.core.port.ChatEventPublisher;
import pl.lingrochat.core.port.ChatSessionCache;

import java.time.LocalDateTime;

/**
 * Serwis do obsługi wskaźników pisania w czasie rzeczywistym
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TypingIndicatorService {

    private final ChatSessionCache chatSessionCache;
    private final ChatEventPublisher chatEventPublisher;

    /**
     * Klient zaczyna/kończy pisać - agent widzi podgląd na żywo
     */
    public void customerTyping(Long chatSessionId, String text, Long organizationId) {
        log.debug("Customer typing in session {}: {}", chatSessionId,
                text != null ? text.substring(0, Math.min(20, text.length())) + "..." : "stopped");

        chatSessionCache.setCustomerTypingPreview(chatSessionId, text);

        // Publikuj event do agentów z podglądem tekstu
        chatEventPublisher.publishToOrganizationChannel(organizationId,
                new ChatEventPublisher.ChatMessage(
                        null,
                        chatSessionId,
                        organizationId,
                        SenderType.CUSTOMER,
                        null,
                        null,
                        text,
                        MessageType.TEXT,
                        LocalDateTime.now(),
                        "TYPING",
                        false
                ));
    }

    /**
     * Agent zaczyna/kończy pisać - klient widzi tylko status "Agent pisze..."
     */
    public void agentTyping(Long chatSessionId, Long agentId, boolean isTyping, Long organizationId) {
        log.debug("Agent {} {} in session {}", agentId, isTyping ? "started typing" : "stopped typing", chatSessionId);

        chatSessionCache.setAgentTyping(chatSessionId, isTyping);

        // Publikuj event do klienta - tylko status, bez podglądu tekstu
        chatEventPublisher.publishToChatChannel(chatSessionId,
                new ChatEventPublisher.ChatMessage(
                        null,
                        chatSessionId,
                        organizationId,
                        SenderType.AGENT,
                        agentId,
                        null,
                        isTyping ? "typing" : null,
                        MessageType.TEXT,
                        LocalDateTime.now(),
                        "TYPING",
                        false
                ));
    }

    /**
     * Pobiera podgląd tekstu pisanego przez klienta
     */
    public String getCustomerTypingPreview(Long chatSessionId) {
        return chatSessionCache.getCustomerTypingPreview(chatSessionId);
    }

    /**
     * Sprawdza czy agent pisze
     */
    public boolean isAgentTyping(Long chatSessionId) {
        return chatSessionCache.getActiveSession(chatSessionId)
                .map(ChatSessionCache.ActiveChatSession::agentTyping)
                .orElse(false);
    }

    /**
     * Sprawdza czy klient pisze
     */
    public boolean isCustomerTyping(Long chatSessionId) {
        return chatSessionCache.getActiveSession(chatSessionId)
                .map(ChatSessionCache.ActiveChatSession::customerTyping)
                .orElse(false);
    }
}
