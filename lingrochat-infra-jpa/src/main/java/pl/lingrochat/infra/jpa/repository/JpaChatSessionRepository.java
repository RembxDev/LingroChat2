package pl.lingrochat.infra.jpa.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pl.lingrochat.core.entity.ChatSession;
import pl.lingrochat.core.entity.enums.ChatStatus;
import pl.lingrochat.core.port.ChatSessionRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface JpaChatSessionRepository extends JpaRepository<ChatSession, Long>, ChatSessionRepository {

    @Override
    @Query("SELECT cs FROM ChatSession cs " +
           "JOIN FETCH cs.customer " +
           "JOIN FETCH cs.organization " +
           "LEFT JOIN FETCH cs.assignedAgent " +
           "WHERE cs.id = :id")
    Optional<ChatSession> findByIdWithDetails(@Param("id") Long id);

    @Override
    List<ChatSession> findByOrganizationId(Long organizationId);

    @Override
    List<ChatSession> findByOrganizationIdAndStatus(Long organizationId, ChatStatus status);

    @Override
    @Query("SELECT cs FROM ChatSession cs " +
           "JOIN FETCH cs.customer " +
           "JOIN FETCH cs.organization " +
           "LEFT JOIN FETCH cs.assignedAgent " +
           "WHERE cs.organization.id = :orgId AND cs.status IN ('PENDING', 'ACTIVE') " +
           "ORDER BY cs.startedAt DESC")
    List<ChatSession> findActiveSessionsByOrganization(@Param("orgId") Long organizationId);

    @Override
    @Query("SELECT cs FROM ChatSession cs WHERE cs.organization.id = :orgId AND cs.startedAt BETWEEN :start AND :end")
    List<ChatSession> findByOrganizationIdAndStartedAtBetween(
            @Param("orgId") Long organizationId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    @Override
    @Query("SELECT COUNT(cs) FROM ChatSession cs WHERE cs.organization.id = :orgId AND cs.status = :status")
    long countByOrganizationIdAndStatus(@Param("orgId") Long organizationId, @Param("status") ChatStatus status);

    @Override
    @Query("SELECT COUNT(cs) FROM ChatSession cs WHERE cs.organization.id = :orgId AND cs.startedAt >= :since")
    long countByOrganizationIdSince(@Param("orgId") Long organizationId, @Param("since") LocalDateTime since);

    @Override
    List<ChatSession> findByAssignedAgentIdAndStatus(Long agentId, ChatStatus status);

    @Override
    @Query("SELECT cs FROM ChatSession cs WHERE cs.customer.id = :customerId AND cs.status = :status")
    Optional<ChatSession> findByCustomerIdAndStatus(@Param("customerId") Long customerId, @Param("status") ChatStatus status);
}
