package pl.lingrochat.infra.redis.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import pl.lingrochat.core.entity.enums.MessageType;
import pl.lingrochat.core.entity.enums.SenderType;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Model wiadomości czatu przechowywany w Redis
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RedisChatMessage implements Serializable {

    private String messageId;
    private Long chatSessionId;
    private Long organizationId;
    private SenderType senderType;
    private Long senderId;
    private String senderName;
    private String content;
    private MessageType messageType;
    private LocalDateTime timestamp;
    private String action;
    private boolean persisted;
}
