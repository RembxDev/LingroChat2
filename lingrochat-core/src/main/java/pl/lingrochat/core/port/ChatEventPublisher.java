package pl.lingrochat.core.port;

import pl.lingrochat.core.entity.enums.MessageType;
import pl.lingrochat.core.entity.enums.SenderType;

import java.time.LocalDateTime;

/**
 * Port dla publikowania zdarzeń czatu (Pub/Sub)
 */
public interface ChatEventPublisher {

    /**
     * Publikuje wiadomość do kanału czatu
     */
    void publishToChatChannel(Long chatSessionId, ChatMessage message);

    /**
     * Publikuje powiadomienie do kanału organizacji
     */
    void publishToOrganizationChannel(Long organizationId, ChatMessage message);

    /**
     * Publikuje wiadomość do kanału globalnego
     */
    void publishToGlobalChannel(ChatMessage message);

    /**
     * Model wiadomości czatu
     */
    record ChatMessage(
            String messageId,
            Long chatSessionId,
            Long organizationId,
            SenderType senderType,
            Long senderId,
            String senderName,
            String content,
            MessageType messageType,
            LocalDateTime timestamp,
            String action,
            boolean persisted
    ) {}
}
