package pl.lingrochat.api.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request dla wskaźnika pisania od klienta (widget)
 * Zawiera podgląd tekstu dla agenta
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerTypingRequest {
    private Long chatSessionId;
    private String text;  // Podgląd tekstu - agent widzi co klient pisze
}
