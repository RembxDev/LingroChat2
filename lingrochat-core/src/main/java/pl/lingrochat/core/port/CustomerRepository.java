package pl.lingrochat.core.port;

import pl.lingrochat.core.entity.Customer;

import java.util.List;
import java.util.Optional;

/**
 * Port dla repozytorium klientów
 */
public interface CustomerRepository {

    Optional<Customer> findById(Long id);

    Optional<Customer> findBySessionId(String sessionId);

    List<Customer> findByOrganizationId(Long organizationId);

    boolean existsBySessionId(String sessionId);

    Customer save(Customer customer);
}
