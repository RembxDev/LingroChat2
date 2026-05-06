package pl.lingrochat.api.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import pl.lingrochat.core.entity.enums.MessageType;
import pl.lingrochat.core.entity.enums.SenderType;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageResponse {
    private Long id;
    private Long chatSessionId;
    private SenderType senderType;
    private Long senderId;
    private String senderName;
    private String content;
    private MessageType messageType;
    private LocalDateTime createdAt;
    private LocalDateTime readAt;
}
