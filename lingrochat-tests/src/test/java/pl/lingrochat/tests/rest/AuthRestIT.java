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
import pl.lingrochat.core.port.OrganizationRepository;
import pl.lingrochat.core.port.UserRepository;
import pl.lingrochat.tests.support.AbstractIntegrationTest;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test integracyjny REST API dla rejestracji i logowania.
 *
 * Obszar: REST API. Kryteria:
 *  - endpoint zwraca poprawny kod HTTP,
 *  - zapisuje dane w PostgreSQL (weryfikacja przez repozytoria).
 */
@DisplayName("REST: rejestracja i logowanie")
class AuthRestIT extends AbstractIntegrationTest {

    @Autowired private UserRepository userRepository;
    @Autowired private OrganizationRepository organizationRepository;

    @Test
    @DisplayName("POST /api/auth/register -> 200 + user i organizacja w PostgreSQL")
    void register_persistsUserAndOrganization() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String email = "user-" + suffix + "@test.local";
        String orgName = "Org-" + suffix;

        Map<String, String> body = Map.of(
                "organizationName", orgName,
                "email", email,
                "password", "Tajne123!",
                "firstName", "Jan",
                "lastName", "Testowy",
                "domain", "test-" + suffix + ".local"
        );

        ResponseEntity<Map> response = restTemplate.postForEntity(url("/api/auth/register"), body, Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsKeys("token", "userId", "email", "role");
        assertThat(response.getBody().get("email")).isEqualTo(email);

        // Persystencja w PostgreSQL
        assertThat(userRepository.findByEmail(email)).isPresent();
        assertThat(organizationRepository.existsByName(orgName)).isTrue();
    }

    @Test
    @DisplayName("POST /api/auth/register z duplikatem email -> 400")
    void register_rejectsDuplicateEmail() {
        var s = fixtures.createBasicScenario();

        Map<String, String> body = Map.of(
                "organizationName", "Inna-" + UUID.randomUUID(),
                "email", s.admin().getEmail(),
                "password", "Tajne123!"
        );

        ResponseEntity<String> response = restTemplate.postForEntity(url("/api/auth/register"), body, String.class);

        assertThat(response.getStatusCode().is4xxClientError()).isTrue();
    }

    @Test
    @DisplayName("POST /api/auth/login z poprawnymi danymi -> 200 + token")
    void login_returnsToken() {
        var s = fixtures.createBasicScenario();

        Map<String, String> body = Map.of(
                "email", s.admin().getEmail(),
                "password", s.adminRawPassword()
        );

        ResponseEntity<Map> response = restTemplate.postForEntity(url("/api/auth/login"), body, Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().get("token")).isNotNull();
    }

    @Test
    @DisplayName("POST /api/auth/login z błędnym hasłem -> 401")
    void login_rejectsBadPassword() {
        var s = fixtures.createBasicScenario();

        Map<String, String> body = Map.of(
                "email", s.admin().getEmail(),
                "password", "ZleHaslo!"
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> response = restTemplate.exchange(
                url("/api/auth/login"), HttpMethod.POST, new HttpEntity<>(body, headers), String.class);

        assertThat(response.getStatusCode()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
    }
}

