package pl.lingrochat.api.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import pl.lingrochat.core.entity.enums.ChatStatus;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatSessionResponse {
    private Long id;
    private ChatStatus status;
    private LocalDateTime startedAt;
    private LocalDateTime endedAt;
    private CustomerInfo customer;
    private AgentInfo assignedAgent;
    private MessageResponse lastMessage;
    private long unreadCount;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CustomerInfo {
        private Long id;
        private String displayName;
        private String pageUrl;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AgentInfo {
        private Long id;
        private String fullName;
        private String avatarUrl;
    }
}
