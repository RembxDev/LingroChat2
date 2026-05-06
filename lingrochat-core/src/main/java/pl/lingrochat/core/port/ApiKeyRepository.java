package pl.lingrochat.core.port;

import pl.lingrochat.core.entity.ApiKey;

import java.util.List;
import java.util.Optional;

/**
 * Port dla repozytorium kluczy API
 */
public interface ApiKeyRepository {

    Optional<ApiKey> findById(Long id);

    Optional<ApiKey> findByKeyValue(String keyValue);

    List<ApiKey> findByOrganizationId(Long organizationId);

    List<ApiKey> findByOrganizationIdAndIsActiveTrue(Long organizationId);

    boolean existsByKeyValue(String keyValue);

    ApiKey save(ApiKey apiKey);
}
