package pl.lingrochat.core.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.lingrochat.core.entity.ApiKey;
import pl.lingrochat.core.entity.Organization;
import pl.lingrochat.core.exception.InvalidApiKeyException;
import pl.lingrochat.core.exception.ResourceNotFoundException;
import pl.lingrochat.core.port.ApiKeyRepository;
import pl.lingrochat.core.port.OrganizationRepository;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ApiKeyService {

    private final ApiKeyRepository apiKeyRepository;
    private final OrganizationRepository organizationRepository;
    private static final SecureRandom secureRandom = new SecureRandom();

    @Transactional
    public ApiKey createApiKey(Long organizationId, String name, String allowedDomain) {
        Organization organization = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Organizacja", organizationId));

        String keyValue = generateApiKey();

        ApiKey apiKey = ApiKey.builder()
                .organization(organization)
                .keyValue(keyValue)
                .name(name)
                .allowedDomain(allowedDomain)
                .build();

        return apiKeyRepository.save(apiKey);
    }

    public List<ApiKey> getApiKeysByOrganization(Long organizationId) {
        return apiKeyRepository.findByOrganizationId(organizationId);
    }

    @Transactional
    public void deactivateApiKey(Long keyId, Long organizationId) {
        ApiKey apiKey = apiKeyRepository.findById(keyId)
                .orElseThrow(() -> new ResourceNotFoundException("Klucz API", keyId));

        if (!apiKey.getOrganization().getId().equals(organizationId)) {
            throw new IllegalArgumentException("Brak dostepu do tego klucza");
        }

        apiKey.setIsActive(false);
        apiKeyRepository.save(apiKey);
    }

    @Transactional
    public ApiKey validateApiKey(String keyValue) {
        ApiKey apiKey = apiKeyRepository.findByKeyValue(keyValue)
                .orElseThrow(() -> new InvalidApiKeyException("Nieprawidlowy klucz API"));

        if (!apiKey.isValid()) {
            throw new InvalidApiKeyException("Klucz API jest nieaktywny lub wygasl");
        }

        apiKey.setLastUsedAt(LocalDateTime.now());
        apiKeyRepository.save(apiKey);

        return apiKey;
    }

    /**
     * Waliduje API Key z weryfikacją domeny Origin/Referer.
     * @param keyValue wartość klucza API
     * @param origin nagłówek Origin lub Referer z żądania
     * @return zwalidowany ApiKey
     * @throws InvalidApiKeyException jeśli klucz jest nieprawidłowy lub domena nie pasuje
     */
    @Transactional
    public ApiKey validateApiKeyWithOrigin(String keyValue, String origin) {
        ApiKey apiKey = validateApiKey(keyValue);

        // Jeśli allowedDomain jest ustawione, sprawdź Origin
        String allowedDomain = apiKey.getAllowedDomain();
        if (allowedDomain != null && !allowedDomain.isBlank()) {
            if (origin == null || origin.isBlank()) {
                throw new InvalidApiKeyException("Brak nagłówka Origin - wymagana weryfikacja domeny");
            }

            // Sprawdź czy origin pasuje do dozwolonej domeny
            if (!isDomainAllowed(origin, allowedDomain)) {
                throw new InvalidApiKeyException("Domena " + origin + " nie jest dozwolona dla tego klucza API");
            }
        }

        return apiKey;
    }

    /**
     * Sprawdza czy origin pasuje do dozwolonej domeny.
     * Obsługuje wildcards (np. *.example.com) i dokładne dopasowania.
     */
    private boolean isDomainAllowed(String origin, String allowedDomain) {
        try {
            // Wyciągnij host z origin (np. "https://example.com" -> "example.com")
            String originHost = origin.replaceFirst("^https?://", "").split("/")[0].split(":")[0];

            // Obsługa wildcard (np. *.example.com)
            if (allowedDomain.startsWith("*.")) {
                String baseDomain = allowedDomain.substring(2);
                return originHost.endsWith("." + baseDomain) || originHost.equals(baseDomain);
            }

            return originHost.equalsIgnoreCase(allowedDomain);
        } catch (Exception e) {
            return false;
        }
    }

    private String generateApiKey() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return "lc_" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public String getKeyPreview(String keyValue) {
        return keyValue.substring(0, 7) + "..." + keyValue.substring(keyValue.length() - 4);
    }
}
