package pl.lingrochat.tests.rest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import pl.lingrochat.tests.support.AbstractIntegrationTest;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test integracyjny REST API dla analityki.
 *
 * Obszar: REST API. Kryterium: HTTP 200 + payload z liczbami pobranymi z PostgreSQL.
 */
@DisplayName("REST: analityka")
class AnalyticsRestIT extends AbstractIntegrationTest {

    @Test
    @DisplayName("GET /api/analytics?days=7 (ADMIN) -> 200 + struktura odpowiedzi")
    void getAnalytics_returnsAggregatedData() {
        var s = fixtures.createBasicScenario();

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(s.adminJwt());

        ResponseEntity<Map> response = restTemplate.exchange(
                url("/api/analytics?days=7"), HttpMethod.GET,
                new HttpEntity<>(headers), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsKeys(
                "totalConversations",
                "totalMessages",
                "averageResponseTime",
                "dailyStats",
                "hourlyStats");
    }

    @Test
    @DisplayName("GET /api/analytics/queue -> 200 + statystyki kolejki")
    void getQueueStats_returnsRedisCounters() {
        var s = fixtures.createBasicScenario();

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(s.adminJwt());

        ResponseEntity<Map> response = restTemplate.exchange(
                url("/api/analytics/queue"), HttpMethod.GET,
                new HttpEntity<>(headers), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsKeys("waitingCount", "onlineAgentsCount");
    }
}

