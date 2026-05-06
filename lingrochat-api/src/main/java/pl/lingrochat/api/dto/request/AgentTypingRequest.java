package pl.lingrochat.api.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request dla wskaźnika pisania od agenta (dashboard)
 * Tylko status - klient nie widzi co agent pisze
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentTypingRequest {
    private Long chatSessionId;
    private boolean typing;  // true = zaczął pisać, false = przestał pisać
}
