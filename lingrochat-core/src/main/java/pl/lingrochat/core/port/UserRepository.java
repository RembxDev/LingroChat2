package pl.lingrochat.core.port;

import pl.lingrochat.core.entity.User;
import pl.lingrochat.core.entity.enums.UserRole;
import pl.lingrochat.core.entity.enums.UserStatus;

import java.util.List;
import java.util.Optional;

/**
 * Port dla repozytorium użytkowników
 */
public interface UserRepository {

    Optional<User> findById(Long id);

    Optional<User> findByEmail(String email);

    Optional<User> findByEmailWithOrganization(String email);

    boolean existsByEmail(String email);

    List<User> findByOrganizationId(Long organizationId);

    List<User> findByOrganizationIdAndRole(Long organizationId, UserRole role);

    List<User> findByOrganizationIdAndStatus(Long organizationId, UserStatus status);

    List<User> findAvailableAgents(Long organizationId);

    User save(User user);

    void delete(User user);
}
