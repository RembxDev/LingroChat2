package pl.lingrochat.core.port;

import pl.lingrochat.core.entity.ChatSession;
import pl.lingrochat.core.entity.enums.ChatStatus;

import java.util.List;
import java.util.Optional;

/**
 * Port dla cache'owania aktywnych sesji czatu
 */
public interface ChatSessionCache {

    /**
     * Rejestruje aktywną sesję czatu
     */
    void registerActiveSession(ChatSession chatSession);

    /**
     * Pobiera aktywną sesję czatu
     */
    Optional<ActiveChatSession> getActiveSession(Long chatSessionId);

    /**
     * Pobiera aktywną sesję czatu na podstawie sesji klienta
     */
    Optional<Long> getActiveChatSessionByCustomer(String customerSessionId);

    /**
     * Pobiera listę aktywnych sesji dla organizacji
     */
    List<ActiveChatSession> getActiveSessionsForOrganization(Long organizationId);

    /**
     * Pobiera liczbę aktywnych sesji
     */
    int getActiveSessionCount(Long organizationId);

    /**
     * Aktualizuje czas ostatniej aktywności
     */
    void updateLastActivity(Long chatSessionId);

    /**
     * Aktualizuje status sesji
     */
    void updateSessionStatus(Long chatSessionId, ChatStatus status);

    /**
     * Przypisuje agenta do sesji
     */
    void assignAgent(Long chatSessionId, Long agentId, String agentName);

    /**
     * Ustawia wskaźnik pisania dla klienta
     */
    void setCustomerTyping(Long chatSessionId, boolean isTyping);

    /**
     * Ustawia wskaźnik pisania dla agenta
     */
    void setAgentTyping(Long chatSessionId, boolean isTyping);

    /**
     * Ustawia podgląd tekstu pisanego przez klienta (agent widzi na żywo)
     */
    void setCustomerTypingPreview(Long chatSessionId, String text);

    /**
     * Pobiera podgląd tekstu pisanego przez klienta
     */
    String getCustomerTypingPreview(Long chatSessionId);

    /**
     * Zamyka sesję
     */
    void closeSession(Long chatSessionId);

    /**
     * Model aktywnej sesji czatu w cache
     */
    record ActiveChatSession(
            Long chatSessionId,
            Long organizationId,
            Long customerId,
            String customerSessionId,
            String customerDisplayName,
            Long assignedAgentId,
            String assignedAgentName,
            ChatStatus status,
            String pageUrl,
            int unreadCount,
            boolean customerTyping,
            boolean agentTyping,
            String customerTypingPreview
    ) {}
}
