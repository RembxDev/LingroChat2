package pl.lingrochat.tests.support;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import pl.lingrochat.core.entity.ApiKey;
import pl.lingrochat.core.entity.Customer;
import pl.lingrochat.core.entity.Organization;
import pl.lingrochat.core.entity.User;
import pl.lingrochat.core.entity.enums.UserRole;
import pl.lingrochat.core.port.ApiKeyRepository;
import pl.lingrochat.core.port.CustomerRepository;
import pl.lingrochat.core.port.OrganizationRepository;
import pl.lingrochat.core.port.UserRepository;
import pl.lingrochat.security.jwt.JwtTokenProvider;

import java.util.UUID;

/**
 * Helper do budowania kompletnych danych testowych:
 * organizacja → admin → klucz API → klient (Customer).
 * Rejestrowany jako bean przez {@link TestSupportConfig}.
 */

public class TestFixtures {

    @Autowired private OrganizationRepository organizationRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private ApiKeyRepository apiKeyRepository;
    @Autowired private CustomerRepository customerRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtTokenProvider jwtTokenProvider;

    @Transactional
    public Scenario createBasicScenario() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        Organization org = organizationRepository.save(Organization.builder()
                .name("Org-" + suffix)
                .domain("test-" + suffix + ".local")
                .build());

        String rawPassword = "SuperHaslo123!";
        User admin = userRepository.save(User.builder()
                .organization(org)
                .email("admin-" + suffix + "@test.local")
                .passwordHash(passwordEncoder.encode(rawPassword))
                .firstName("Admin")
                .lastName("Testowy")
                .role(UserRole.ADMIN)
                .build());

        ApiKey apiKey = apiKeyRepository.save(ApiKey.builder()
                .organization(org)
                .keyValue("lc_test_" + suffix + UUID.randomUUID())
                .name("Test API Key")
                .isActive(true)
                .build());

        Customer customer = customerRepository.save(Customer.builder()
                .organization(org)
                .sessionId(UUID.randomUUID().toString())
                .pageUrl("https://test.local/page")
                .build());

        String jwt = jwtTokenProvider.generateToken(admin.getId(), admin.getEmail(), admin.getRole().name());

        return new Scenario(org, admin, rawPassword, apiKey, customer, jwt);
    }

    public record Scenario(
            Organization organization,
            User admin,
            String adminRawPassword,
            ApiKey apiKey,
            Customer customer,
            String adminJwt
    ) {}

    public record AgentAccount(
            User agent,
            String rawPassword,
            String jwt
    ) {}

    /**
     * Tworzy token JWT dla użytkownika z rolą AGENT przypisanego do podanej organizacji.
     * Wykorzystywane w testach RBAC (np. weryfikacja 403 dla endpointów admina).
     */
    @Transactional
    public String createAgentJwtFor(Long organizationId) {
        return createAgentAccountFor(organizationId).jwt();
    }

    /**
     * Tworzy pełne konto agenta razem z tokenem JWT.
     * Przydatne w testach dostępu do przypisanych czatów i scenariuszach wielu agentów.
     */
    @Transactional
    public AgentAccount createAgentAccountFor(Long organizationId) {
        Organization org = organizationRepository.findById(organizationId).orElseThrow();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String rawPassword = "agentPass1!";
        User agent = userRepository.save(User.builder()
                .organization(org)
                .email("agent-" + suffix + "@test.local")
                .passwordHash(passwordEncoder.encode(rawPassword))
                .firstName("Agent")
                .lastName("Test-" + suffix)
                .role(UserRole.AGENT)
                .build());
        String jwt = jwtTokenProvider.generateToken(agent.getId(), agent.getEmail(), agent.getRole().name());
        return new AgentAccount(agent, rawPassword, jwt);
    }

    /**
     * Scenariusz z kluczem API ograniczonym do konkretnej domeny.
     */
    @Transactional
    public Scenario createScenarioWithDomainRestrictedKey(String allowedDomain) {
        Scenario base = createBasicScenario();
        ApiKey restricted = apiKeyRepository.save(ApiKey.builder()
                .organization(base.organization())
                .keyValue("lc_dom_" + UUID.randomUUID())
                .name("Klucz domenowy")
                .allowedDomain(allowedDomain)
                .isActive(true)
                .build());
        return new Scenario(
                base.organization(), base.admin(), base.adminRawPassword(),
                restricted, base.customer(), base.adminJwt()
        );
    }
}

