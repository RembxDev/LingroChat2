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
import pl.lingrochat.core.service.ChatService;
import pl.lingrochat.tests.support.AbstractIntegrationTest;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Testy integracyjne REST API dla fallbacku wskaźników pisania.
 */
@DisplayName("REST: wskaźnik pisania")
class TypingRestIT extends AbstractIntegrationTest {

    @Autowired private ChatService chatService;

    @Test
    @DisplayName("POST /api/typing/customer + GET /api/typing/{id}/preview -> podgląd tekstu klienta")
    void customerTyping_storesPreviewForAgent() {
        var s = fixtures.createBasicScenario();
        var chat = chatService.startChatSession(s.customer().getSessionId(), "Start rozmowy");

        Map<String, Object> body = Map.of(
                "chatSessionId", chat.getId(),
                "text", "Piszę szczegóły problemu"
        );

        ResponseEntity<Void> typingResponse = restTemplate.exchange(
                url("/api/typing/customer"), HttpMethod.POST,
                new HttpEntity<>(body, jsonAuthHeaders(s.adminJwt())), Void.class);

        assertThat(typingResponse.getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<Map> previewResponse = restTemplate.exchange(
                url("/api/typing/" + chat.getId() + "/preview"), HttpMethod.GET,
                new HttpEntity<>(authHeaders(s.adminJwt())), Map.class);

        assertThat(previewResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(previewResponse.getBody().get("senderType")).isEqualTo("CUSTOMER");
        assertThat(previewResponse.getBody().get("typingPreview")).isEqualTo("Piszę szczegóły problemu");
        assertThat(previewResponse.getBody()).containsEntry("isTyping", Boolean.TRUE);
    }

    @Test
    @DisplayName("POST /api/typing/agent + GET /api/typing/{id} -> status AGENT typing")
    void agentTyping_setsAgentTypingStatus() {
        var s = fixtures.createBasicScenario();
        var chat = chatService.startChatSession(s.customer().getSessionId(), "Start rozmowy");

        Map<String, Object> body = Map.of(
                "chatSessionId", chat.getId(),
                "typing", true
        );

        ResponseEntity<Void> typingResponse = restTemplate.exchange(
                url("/api/typing/agent"), HttpMethod.POST,
                new HttpEntity<>(body, jsonAuthHeaders(s.adminJwt())), Void.class);

        assertThat(typingResponse.getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<Map> statusResponse = restTemplate.exchange(
                url("/api/typing/" + chat.getId()), HttpMethod.GET,
                new HttpEntity<>(authHeaders(s.adminJwt())), Map.class);

        assertThat(statusResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(statusResponse.getBody().get("senderType")).isEqualTo("AGENT");
        assertThat(statusResponse.getBody()).containsEntry("isTyping", Boolean.TRUE);
    }

    private HttpHeaders authHeaders(String jwt) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwt);
        return headers;
    }

    private HttpHeaders jsonAuthHeaders(String jwt) {
        HttpHeaders headers = authHeaders(jwt);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }
}

