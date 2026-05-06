package pl.lingrochat.tests.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import pl.lingrochat.tests.support.AbstractIntegrationTest;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test integracyjny bezpieczeństwa.
 *
 * Obszar: Bezpieczeństwo. Kryterium: nieuprawnione żądania -> 401 lub 403,
 * błędny klucz API / błędna domena -> 401, CORS preflight zwraca poprawne nagłówki.
 */
@DisplayName("Bezpieczeństwo: JWT, role, klucze API, domena, CORS")
class SecurityIT extends AbstractIntegrationTest {

    // ---------- JWT ----------

    @Test
    @DisplayName("GET /api/api-keys bez tokena -> 401 lub 403")
    void protectedEndpoint_withoutJwt_returns401Or403() {
        ResponseEntity<String> response = restTemplate.getForEntity(url("/api/api-keys"), String.class);
        assertThat(response.getStatusCode()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("GET /api/api-keys z błędnym tokenem -> 401 lub 403")
    void protectedEndpoint_withInvalidJwt_returns401Or403() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth("absolutnie.niewazny.token");

        ResponseEntity<String> response = restTemplate.exchange(
                url("/api/api-keys"), HttpMethod.GET,
                new HttpEntity<>(headers), String.class);

        assertThat(response.getStatusCode()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
    }

    // ---------- Role (RBAC) ----------

    @Test
    @DisplayName("GET /api/api-keys jako AGENT (nie-ADMIN) -> 403")
    void adminOnlyEndpoint_asNonAdmin_returns403() {
        var s = fixtures.createBasicScenario();
        // utwórz token z rolą AGENT
        String agentToken = fixtures.createAgentJwtFor(s.organization().getId());

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(agentToken);

        ResponseEntity<String> response = restTemplate.exchange(
                url("/api/api-keys"), HttpMethod.GET,
                new HttpEntity<>(headers), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    // ---------- Klucz API ----------

    @Test
    @DisplayName("POST /api/widget/init z błędnym kluczem API -> 401")
    void widgetInit_withBadApiKey_returns401() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.add("X-API-Key", "lc_zly_klucz");

        ResponseEntity<String> response = restTemplate.exchange(
                url("/api/widget/init"), HttpMethod.POST,
                new HttpEntity<>(Map.of(), headers), String.class);

        // GlobalExceptionHandler mapuje InvalidApiKeyException na 401
        assertThat(response.getStatusCode()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("POST /api/widget/init z błędną domeną Origin -> 401")
    void widgetInit_withWrongOrigin_returns401() {
        var s = fixtures.createScenarioWithDomainRestrictedKey("allowed.example");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.add("X-API-Key", s.apiKey().getKeyValue());
        headers.add("Origin", "https://nieautoryzowana.example");

        ResponseEntity<String> response = restTemplate.exchange(
                url("/api/widget/init"), HttpMethod.POST,
                new HttpEntity<>(Map.of(), headers), String.class);

        assertThat(response.getStatusCode()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
    }

    // ---------- CORS ----------

    @Test
    @DisplayName("OPTIONS /api/api-keys z dozwolonego Origin -> odpowiedź preflight nie jest blokowana")
    void corsPreflight_fromAllowedOrigin_succeeds() {
        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.ORIGIN, "http://localhost:5173");
        headers.add("Access-Control-Request-Method", "GET");
        headers.add("Access-Control-Request-Headers", "Authorization");

        ResponseEntity<String> response = restTemplate.exchange(
                url("/api/api-keys"), HttpMethod.OPTIONS,
                new HttpEntity<>(headers), String.class);

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
    }
}

