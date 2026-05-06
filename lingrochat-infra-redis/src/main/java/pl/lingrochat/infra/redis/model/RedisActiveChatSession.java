package pl.lingrochat.infra.redis.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import pl.lingrochat.core.entity.enums.ChatStatus;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * Aktywna sesja czatu przechowywana w Redis
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RedisActiveChatSession implements Serializable {

    private Long chatSessionId;
    private Long organizationId;
    private Long customerId;
    private String customerSessionId;
    private String customerDisplayName;
    private Long assignedAgentId;
    private String assignedAgentName;
    private ChatStatus status;
    private LocalDateTime startedAt;
    private LocalDateTime lastActivityAt;
    private String pageUrl;

    @Builder.Default
    private Set<String> subscriberIds = new HashSet<>();

    private int unreadCount;
    private boolean customerTyping;
    private boolean agentTyping;
    private String customerTypingPreview;
}
