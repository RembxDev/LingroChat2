package pl.lingrochat.core.port;

import pl.lingrochat.core.entity.Message;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Port dla repozytorium wiadomości
 */
public interface MessageRepository {

    Optional<Message> findById(Long id);

    List<Message> findByChatSessionIdOrderByCreatedAtAsc(Long chatSessionId);

    List<Message> findByOrganizationIdAndCreatedAtBetween(Long organizationId, LocalDateTime start, LocalDateTime end);

    long countByOrganizationIdAndCreatedAtBetween(Long organizationId, LocalDateTime start, LocalDateTime end);

    long countByAgentIdAndCreatedAtBetween(Long agentId, LocalDateTime start, LocalDateTime end);

    long countUnreadMessages(Long chatSessionId);

    void markAllAsRead(Long chatSessionId, LocalDateTime readAt);

    Message save(Message message);
}
