package pl.lingrochat.core.port;

import pl.lingrochat.core.entity.ChatSession;
import pl.lingrochat.core.entity.enums.MessageType;
import pl.lingrochat.core.entity.enums.SenderType;

import java.time.LocalDateTime;

/**
 * Port dla wysyłania wiadomości przez WebSocket
 */
public interface WebSocketMessageSender {

    /**
     * Wysyła wiadomość do czatu
     */
    void sendMessageToChat(Long chatSessionId, MessagePayload message);

    /**
     * Powiadamia o nowym czacie
     */
    void notifyNewChat(ChatSession session, String firstMessageContent);

    /**
     * Powiadamia o dołączeniu agenta
     */
    void notifyAgentJoined(Long chatSessionId, String agentName);

    /**
     * Powiadamia o zamknięciu czatu
     */
    void notifyChatClosed(Long chatSessionId, Long organizationId);

    /**
     * Wysyła wskaźnik pisania
     */
    void sendTypingIndicator(Long chatSessionId, String senderName, boolean isTyping);

    /**
     * Payload wiadomości
     */
    record MessagePayload(
            Long id,
            Long chatSessionId,
            SenderType senderType,
            Long senderId,
            String senderName,
            String content,
            MessageType messageType,
            LocalDateTime createdAt,
            LocalDateTime readAt
    ) {}
}
