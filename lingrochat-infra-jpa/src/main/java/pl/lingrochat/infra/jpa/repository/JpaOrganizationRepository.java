package pl.lingrochat.infra.jpa.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pl.lingrochat.core.entity.Organization;
import pl.lingrochat.core.port.OrganizationRepository;

import java.util.Optional;

@Repository
public interface JpaOrganizationRepository extends JpaRepository<Organization, Long>, OrganizationRepository {

    @Override
    Optional<Organization> findByName(String name);

    @Override
    Optional<Organization> findByDomain(String domain);

    @Override
    boolean existsByName(String name);

    @Override
    boolean existsByDomain(String domain);
}
