package pl.lingrochat.tests.rest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import pl.lingrochat.core.port.ApiKeyRepository;
import pl.lingrochat.tests.support.AbstractIntegrationTest;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test integracyjny REST API dla kluczy API.
 *
 * Obszar: REST API. Kryterium: HTTP 200 + zapis w PostgreSQL (ApiKeyRepository).
 */
@DisplayName("REST: zarządzanie kluczami API")
class ApiKeyRestIT extends AbstractIntegrationTest {

    @Autowired private ApiKeyRepository apiKeyRepository;

    @Test
    @DisplayName("POST /api/api-keys (ADMIN) -> 200 + klucz w bazie")
    void createApiKey_persistsAndReturnsValue() {
        var s = fixtures.createBasicScenario();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(s.adminJwt());

        Map<String, String> body = Map.of(
                "name", "Klucz testowy",
                "allowedDomain", "test.local"
        );

        ResponseEntity<Map> response = restTemplate.exchange(
                url("/api/api-keys"), HttpMethod.POST,
                new HttpEntity<>(body, headers), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().get("keyValue")).isNotNull();
        assertThat(response.getBody().get("name")).isEqualTo("Klucz testowy");

        // Persystencja
        var orgKeys = apiKeyRepository.findByOrganizationId(s.organization().getId());
        assertThat(orgKeys).hasSizeGreaterThanOrEqualTo(2); // klucz z fixtures + nowy
    }

    @Test
    @DisplayName("GET /api/api-keys (ADMIN) -> 200 + lista")
    void listApiKeys_returnsAll() {
        var s = fixtures.createBasicScenario();

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(s.adminJwt());

        ResponseEntity<List> response = restTemplate.exchange(
                url("/api/api-keys"), HttpMethod.GET,
                new HttpEntity<>(headers), List.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotEmpty();
    }

    @Test
    @DisplayName("DELETE /api/api-keys/{id} (ADMIN) -> 200 + klucz nieaktywny")
    void deactivateApiKey_marksKeyInactive() {
        var s = fixtures.createBasicScenario();

        ResponseEntity<Void> response = restTemplate.exchange(
                url("/api/api-keys/" + s.apiKey().getId()), HttpMethod.DELETE,
                new HttpEntity<>(authHeaders(s.adminJwt())), Void.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(apiKeyRepository.findById(s.apiKey().getId()).orElseThrow().getIsActive()).isFalse();
    }

    @Test
    @DisplayName("DELETE /api/api-keys/{id} dla klucza innej organizacji -> 400 i klucz pozostaje aktywny")
    void deactivateApiKey_fromAnotherOrganization_isRejected() {
        var owner = fixtures.createBasicScenario();
        var other = fixtures.createBasicScenario();

        ResponseEntity<String> response = restTemplate.exchange(
                url("/api/api-keys/" + owner.apiKey().getId()), HttpMethod.DELETE,
                new HttpEntity<>(authHeaders(other.adminJwt())), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(apiKeyRepository.findById(owner.apiKey().getId()).orElseThrow().getIsActive()).isTrue();
    }

    @Test
    @DisplayName("POST /api/widget/init ze zdezaktywowanym kluczem -> 401")
    void widgetInit_withDeactivatedApiKey_returns401() {
        var s = fixtures.createBasicScenario();

        restTemplate.exchange(
                url("/api/api-keys/" + s.apiKey().getId()), HttpMethod.DELETE,
                new HttpEntity<>(authHeaders(s.adminJwt())), Void.class);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.add("X-API-Key", s.apiKey().getKeyValue());

        ResponseEntity<String> response = restTemplate.exchange(
                url("/api/widget/init"), HttpMethod.POST,
                new HttpEntity<>(Map.of("pageUrl", "https://test.local"), headers), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private HttpHeaders authHeaders(String jwt) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwt);
        return headers;
    }
}

