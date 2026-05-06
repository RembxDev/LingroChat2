package pl.lingrochat.infra.jpa.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pl.lingrochat.core.entity.Customer;
import pl.lingrochat.core.port.CustomerRepository;

import java.util.List;
import java.util.Optional;

@Repository
public interface JpaCustomerRepository extends JpaRepository<Customer, Long>, CustomerRepository {

    @Override
    @Query("SELECT c FROM Customer c JOIN FETCH c.organization WHERE c.sessionId = :sessionId")
    Optional<Customer> findBySessionId(@Param("sessionId") String sessionId);

    @Override
    List<Customer> findByOrganizationId(Long organizationId);

    @Override
    boolean existsBySessionId(String sessionId);
}
