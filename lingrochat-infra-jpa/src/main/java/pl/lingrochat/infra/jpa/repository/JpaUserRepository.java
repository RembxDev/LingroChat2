package pl.lingrochat.infra.jpa.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pl.lingrochat.core.entity.User;
import pl.lingrochat.core.entity.enums.UserRole;
import pl.lingrochat.core.entity.enums.UserStatus;
import pl.lingrochat.core.port.UserRepository;

import java.util.List;
import java.util.Optional;

@Repository
public interface JpaUserRepository extends JpaRepository<User, Long>, UserRepository {

    @Override
    Optional<User> findByEmail(String email);

    @Override
    @Query("SELECT u FROM User u JOIN FETCH u.organization WHERE u.email = :email")
    Optional<User> findByEmailWithOrganization(@Param("email") String email);

    @Override
    boolean existsByEmail(String email);

    @Override
    List<User> findByOrganizationId(Long organizationId);

    @Override
    List<User> findByOrganizationIdAndRole(Long organizationId, UserRole role);

    @Override
    List<User> findByOrganizationIdAndStatus(Long organizationId, UserStatus status);

    @Override
    @Query("SELECT u FROM User u WHERE u.organization.id = :orgId AND u.status = 'ONLINE' AND u.role = 'AGENT'")
    List<User> findAvailableAgents(@Param("orgId") Long organizationId);
}
