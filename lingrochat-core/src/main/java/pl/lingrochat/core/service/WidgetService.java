package pl.lingrochat.core.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.lingrochat.core.entity.ApiKey;
import pl.lingrochat.core.entity.ChatSession;
import pl.lingrochat.core.entity.Customer;
import pl.lingrochat.core.entity.Organization;
import pl.lingrochat.core.entity.enums.ChatStatus;
import pl.lingrochat.core.entity.enums.UserStatus;
import pl.lingrochat.core.port.ChatSessionRepository;
import pl.lingrochat.core.port.CustomerRepository;
import pl.lingrochat.core.port.UserRepository;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class WidgetService {

    private final CustomerRepository customerRepository;
    private final ChatSessionRepository chatSessionRepository;
    private final UserRepository userRepository;
    private final ApiKeyService apiKeyService;

    @Transactional
    public WidgetInitResult initializeWidget(String apiKeyValue,
                                              String existingSessionId,
                                              String pageUrl,
                                              String userAgent,
                                              String ipAddress) {
        return initializeWidgetWithOrigin(apiKeyValue, existingSessionId, pageUrl, userAgent, ipAddress, null);
    }

    /**
     * Inicjalizuje widget z walidacją domeny Origin.
     */
    @Transactional
    public WidgetInitResult initializeWidgetWithOrigin(String apiKeyValue,
                                                        String existingSessionId,
                                                        String pageUrl,
                                                        String userAgent,
                                                        String ipAddress,
                                                        String origin) {
        log.info("Initializing widget - apiKey starts with: {}, origin: {}",
                apiKeyValue != null ? apiKeyValue.substring(0, Math.min(10, apiKeyValue.length())) : "null",
                origin);

        // Waliduj API Key z weryfikacją Origin
        ApiKey apiKey = apiKeyService.validateApiKeyWithOrigin(apiKeyValue, origin);
        log.info("API Key validated - org: {}", apiKey.getOrganization().getName());

        Organization organization = apiKey.getOrganization();

        Customer customer;
        if (existingSessionId != null) {
            log.info("Looking for existing customer session: {}", existingSessionId);
            customer = customerRepository.findBySessionId(existingSessionId)
                    .orElseGet(() -> createNewCustomer(organization, pageUrl, userAgent, ipAddress));
        } else {
            log.info("No existing session, creating new customer");
            customer = createNewCustomer(organization, pageUrl, userAgent, ipAddress);
        }

        updateCustomerData(customer, pageUrl);
        log.info("Customer ready - id: {}, sessionId: {}", customer.getId(), customer.getSessionId());

        Optional<ChatSession> activeSession = chatSessionRepository
                .findByCustomerIdAndStatus(customer.getId(), ChatStatus.ACTIVE);

        if (activeSession.isEmpty()) {
            activeSession = chatSessionRepository
                    .findByCustomerIdAndStatus(customer.getId(), ChatStatus.PENDING);
        }

        boolean agentsAvailable = !userRepository
                .findByOrganizationIdAndStatus(organization.getId(), UserStatus.ONLINE)
                .isEmpty();

        return new WidgetInitResult(
                customer.getSessionId(),
                activeSession.map(ChatSession::getId).orElse(null),
                organization.getName(),
                organization.getWidgetColor(),
                organization.getWelcomeMessage(),
                agentsAvailable
        );
    }

    private Customer createNewCustomer(Organization organization, String pageUrl,
                                        String userAgent, String ipAddress) {
        Customer customer = Customer.builder()
                .organization(organization)
                .sessionId(UUID.randomUUID().toString())
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .pageUrl(pageUrl)
                .lastSeenAt(LocalDateTime.now())
                .build();

        return customerRepository.save(customer);
    }

    private void updateCustomerData(Customer customer, String pageUrl) {
        boolean updated = false;

        if (pageUrl != null && !pageUrl.equals(customer.getPageUrl())) {
            customer.setPageUrl(pageUrl);
            updated = true;
        }

        customer.setLastSeenAt(LocalDateTime.now());

        if (updated) {
            customerRepository.save(customer);
        }
    }

    public record WidgetInitResult(
            String customerSessionId,
            Long chatSessionId,
            String organizationName,
            String widgetColor,
            String welcomeMessage,
            boolean agentsAvailable
    ) {}
}
