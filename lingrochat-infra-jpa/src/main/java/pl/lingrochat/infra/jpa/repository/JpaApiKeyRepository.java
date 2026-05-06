package pl.lingrochat.infra.jpa.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pl.lingrochat.core.entity.ApiKey;
import pl.lingrochat.core.port.ApiKeyRepository;

import java.util.List;
import java.util.Optional;

@Repository
public interface JpaApiKeyRepository extends JpaRepository<ApiKey, Long>, ApiKeyRepository {

    @Override
    @Query("SELECT a FROM ApiKey a JOIN FETCH a.organization WHERE a.keyValue = :keyValue")
    Optional<ApiKey> findByKeyValue(@Param("keyValue") String keyValue);

    @Override
    List<ApiKey> findByOrganizationId(Long organizationId);

    @Override
    List<ApiKey> findByOrganizationIdAndIsActiveTrue(Long organizationId);

    @Override
    boolean existsByKeyValue(String keyValue);
}
