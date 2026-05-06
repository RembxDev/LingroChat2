package pl.lingrochat.core.port;

import pl.lingrochat.core.entity.Organization;

import java.util.Optional;

/**
 * Port dla repozytorium organizacji
 */
public interface OrganizationRepository {

    Optional<Organization> findById(Long id);

    Optional<Organization> findByName(String name);

    Optional<Organization> findByDomain(String domain);

    boolean existsByName(String name);

    boolean existsByDomain(String domain);

    Organization save(Organization organization);
}
