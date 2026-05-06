package pl.lingrochat.infra.jpa.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pl.lingrochat.core.entity.Message;
import pl.lingrochat.core.port.MessageRepository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface JpaMessageRepository extends JpaRepository<Message, Long>, MessageRepository {

    @Override
    List<Message> findByChatSessionIdOrderByCreatedAtAsc(Long chatSessionId);

    @Override
    @Query("SELECT m FROM Message m WHERE m.chatSession.organization.id = :orgId AND m.createdAt BETWEEN :start AND :end")
    List<Message> findByOrganizationIdAndCreatedAtBetween(
            @Param("orgId") Long organizationId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    @Override
    @Query("SELECT COUNT(m) FROM Message m WHERE m.chatSession.organization.id = :orgId AND m.createdAt BETWEEN :start AND :end")
    long countByOrganizationIdAndCreatedAtBetween(
            @Param("orgId") Long organizationId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    @Override
    @Query("SELECT COUNT(m) FROM Message m WHERE m.senderId = :agentId AND m.senderType = 'AGENT' AND m.createdAt BETWEEN :start AND :end")
    long countByAgentIdAndCreatedAtBetween(
            @Param("agentId") Long agentId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    @Override
    @Query("SELECT COUNT(m) FROM Message m WHERE m.chatSession.id = :sessionId AND m.readAt IS NULL")
    long countUnreadMessages(@Param("sessionId") Long chatSessionId);

    @Override
    @Modifying
    @Query("UPDATE Message m SET m.readAt = :readAt WHERE m.chatSession.id = :sessionId AND m.readAt IS NULL")
    void markAllAsRead(@Param("sessionId") Long chatSessionId, @Param("readAt") LocalDateTime readAt);
}
