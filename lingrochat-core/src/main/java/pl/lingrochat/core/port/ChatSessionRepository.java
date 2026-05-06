package pl.lingrochat.core.port;

import pl.lingrochat.core.entity.ChatSession;
import pl.lingrochat.core.entity.enums.ChatStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Port dla repozytorium sesji czatu
 */
public interface ChatSessionRepository {

    Optional<ChatSession> findById(Long id);
    
    Optional<ChatSession> findByIdWithDetails(Long id);
    
    List<ChatSession> findByOrganizationId(Long organizationId);
    
    List<ChatSession> findByOrganizationIdAndStatus(Long organizationId, ChatStatus status);
    
    List<ChatSession> findActiveSessionsByOrganization(Long organizationId);
    
    List<ChatSession> findByOrganizationIdAndStartedAtBetween(Long organizationId, LocalDateTime start, LocalDateTime end);
    
    long countByOrganizationIdAndStatus(Long organizationId, ChatStatus status);
    
    long countByOrganizationIdSince(Long organizationId, LocalDateTime since);
    
    List<ChatSession> findByAssignedAgentIdAndStatus(Long agentId, ChatStatus status);
    
    Optional<ChatSession> findByCustomerIdAndStatus(Long customerId, ChatStatus status);
    
    ChatSession save(ChatSession chatSession);
}
