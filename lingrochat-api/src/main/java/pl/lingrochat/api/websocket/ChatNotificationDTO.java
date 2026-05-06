package pl.lingrochat.api.websocket;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatNotificationDTO {
    private Long chatSessionId;
    private Long organizationId;
    private String customerDisplayName;
    private String pageUrl;
    private String firstMessage;
    private String action;
}
