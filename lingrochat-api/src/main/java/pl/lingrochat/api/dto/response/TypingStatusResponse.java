package pl.lingrochat.api.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response dla statusu pisania wysyłany przez WebSocket
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TypingStatusResponse {
    private Long chatSessionId;
    private String senderType;  // "AGENT" lub "CUSTOMER"
    private Long senderId;
    private String senderName;
    @JsonProperty("isTyping")
    private boolean typing;

    private String typingPreview;  // Tylko dla agentów - podgląd tekstu klienta
}
