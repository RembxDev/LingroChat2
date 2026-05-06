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
import pl.lingrochat.core.entity.enums.ChatStatus;
import pl.lingrochat.core.entity.enums.SenderType;
import pl.lingrochat.core.port.ChatSessionRepository;
import pl.lingrochat.core.port.MessageRepository;
import pl.lingrochat.core.service.ChatService;
import pl.lingrochat.tests.support.AbstractIntegrationTest;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test integracyjny REST API dla widgetu (start czatu).
 *
 * Obszar: REST API. Kryterium: HTTP 200 + zapis sesji + wiadomości w PostgreSQL.
 */
@DisplayName("REST: widget - start sesji czatu")
class WidgetChatRestIT extends AbstractIntegrationTest {

    @Autowired private ChatSessionRepository chatSessionRepository;
    @Autowired private MessageRepository messageRepository;
    @Autowired private ChatService chatService;

    @Test
    @DisplayName("POST /api/widget/chat/start -> 200 + sesja PENDING + 1. wiadomość w DB")
    void startChat_persistsSessionAndMessage() {
        var s = fixtures.createBasicScenario();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.add("X-API-Key", s.apiKey().getKeyValue());
        headers.add("X-Customer-Session", s.customer().getSessionId());

        Map<String, String> body = Map.of(
                "content", "Cześć, mam problem z zamówieniem",
                "messageType", "TEXT"
        );

        ResponseEntity<Map> response = restTemplate.exchange(
                url("/api/widget/chat/start"), HttpMethod.POST,
                new HttpEntity<>(body, headers), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().get("status")).isEqualTo("PENDING");
        Long chatId = ((Number) response.getBody().get("id")).longValue();

        // Persystencja sesji w PostgreSQL
        var session = chatSessionRepository.findById(chatId).orElseThrow();
        assertThat(session.getStatus()).isEqualTo(ChatStatus.PENDING);
        assertThat(session.getCustomer().getId()).isEqualTo(s.customer().getId());

        // Persystencja wiadomości
        var messages = messageRepository.findByChatSessionIdOrderByCreatedAtAsc(chatId);
        assertThat(messages).hasSize(1);
        assertThat(messages.get(0).getContent()).isEqualTo("Cześć, mam problem z zamówieniem");
    }

    @Test
    @DisplayName("POST /api/widget/init -> 200 + customerSessionId")
    void widgetInit_returnsConfig() {
        var s = fixtures.createBasicScenario();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.add("X-API-Key", s.apiKey().getKeyValue());

        Map<String, String> body = Map.of("pageUrl", "https://test.local/page");

        ResponseEntity<Map> response = restTemplate.exchange(
                url("/api/widget/init"), HttpMethod.POST,
                new HttpEntity<>(body, headers), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsKeys("customerSessionId", "config");
    }

    @Test
    @DisplayName("POST /api/widget/init z istniejącą sesją klienta -> zwraca tę samą customerSessionId")
    void widgetInit_withExistingCustomerSession_reusesSession() {
        var s = fixtures.createBasicScenario();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.add("X-API-Key", s.apiKey().getKeyValue());
        headers.add("X-Customer-Session", s.customer().getSessionId());

        ResponseEntity<Map> response = restTemplate.exchange(
                url("/api/widget/init"), HttpMethod.POST,
                new HttpEntity<>(Map.of("pageUrl", "https://test.local/updated"), headers), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().get("customerSessionId")).isEqualTo(s.customer().getSessionId());
    }

    @Test
    @DisplayName("POST /api/widget/init z dozwolonym Referer dla klucza domenowego -> 200")
    void widgetInit_withAllowedRefererForDomainRestrictedKey_succeeds() {
        var s = fixtures.createScenarioWithDomainRestrictedKey("allowed.example");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.add("X-API-Key", s.apiKey().getKeyValue());
        headers.add("Referer", "https://allowed.example/product/123");

        ResponseEntity<Map> response = restTemplate.exchange(
                url("/api/widget/init"), HttpMethod.POST,
                new HttpEntity<>(Map.of("pageUrl", "https://allowed.example/product"), headers), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsKeys("customerSessionId", "config");
    }

    @Test
    @DisplayName("POST /api/widget/chat/{id}/messages -> zapis kolejnej wiadomości klienta")
    void sendCustomerMessage_persistsMessage() {
        var s = fixtures.createBasicScenario();
        var chat = chatService.startChatSession(s.customer().getSessionId(), "Pierwsza wiadomość");

        HttpHeaders headers = widgetHeaders(s.apiKey().getKeyValue(), s.customer().getSessionId());
        Map<String, String> body = Map.of("content", "Doprecyzowanie problemu", "messageType", "TEXT");

        ResponseEntity<Map> response = restTemplate.exchange(
                url("/api/widget/chat/" + chat.getId() + "/messages"), HttpMethod.POST,
                new HttpEntity<>(body, headers), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().get("content")).isEqualTo("Doprecyzowanie problemu");
        assertThat(response.getBody().get("senderType")).isEqualTo("CUSTOMER");

        var messages = messageRepository.findByChatSessionIdOrderByCreatedAtAsc(chat.getId());
        assertThat(messages).hasSize(2);
        assertThat(messages.get(1).getSenderType()).isEqualTo(SenderType.CUSTOMER);
    }

    @Test
    @DisplayName("GET /api/widget/chat/{id}/messages -> historia wiadomości klienta i agenta")
    void getWidgetMessages_returnsHistory() {
        var s = fixtures.createBasicScenario();
        var chat = chatService.startChatSession(s.customer().getSessionId(), "Klient: start");
        chatService.sendAgentMessage(chat.getId(), s.admin().getId(), "Agent: odpowiedź", "TEXT");

        ResponseEntity<List> response = restTemplate.exchange(
                url("/api/widget/chat/" + chat.getId() + "/messages"), HttpMethod.GET,
                new HttpEntity<>(widgetHeaders(s.apiKey().getKeyValue(), s.customer().getSessionId())), List.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(2);
        assertThat(response.getBody()).anySatisfy(item ->
                assertThat(((Map<?, ?>) item).get("content")).isEqualTo("Klient: start")
        );
        assertThat(response.getBody()).anySatisfy(item ->
                assertThat(((Map<?, ?>) item).get("content")).isEqualTo("Agent: odpowiedź")
        );
    }

    @Test
    @DisplayName("POST /api/widget/chat/{id}/rate po zamknięciu czatu -> zapis oceny")
    void rateClosedChat_persistsRating() {
        var s = fixtures.createBasicScenario();
        var chat = chatService.startChatSession(s.customer().getSessionId(), "Proszę o pomoc");
        chatService.assignAgent(chat.getId(), s.admin().getId());
        chatService.closeChatSession(chat.getId(), s.admin().getId());

        Map<String, Object> body = Map.of("rating", 5, "comment", "Bardzo dobra pomoc");

        ResponseEntity<Void> response = restTemplate.exchange(
                url("/api/widget/chat/" + chat.getId() + "/rate"), HttpMethod.POST,
                new HttpEntity<>(body, widgetHeaders(s.apiKey().getKeyValue(), s.customer().getSessionId())), Void.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);

        var persisted = chatSessionRepository.findById(chat.getId()).orElseThrow();
        assertThat(persisted.getRating()).isEqualTo(5);
        assertThat(persisted.getRatingComment()).isEqualTo("Bardzo dobra pomoc");
    }

    @Test
    @DisplayName("POST /api/widget/chat/{id}/rate przed zamknięciem czatu -> 400")
    void rateOpenChat_returns400() {
        var s = fixtures.createBasicScenario();
        var chat = chatService.startChatSession(s.customer().getSessionId(), "Proszę o pomoc");

        ResponseEntity<String> response = restTemplate.exchange(
                url("/api/widget/chat/" + chat.getId() + "/rate"), HttpMethod.POST,
                new HttpEntity<>(Map.of("rating", 4), widgetHeaders(s.apiKey().getKeyValue(), s.customer().getSessionId())), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    @DisplayName("POST /api/widget/chat/{id}/messages z pustą treścią -> 400")
    void sendCustomerMessage_withBlankContent_returns400() {
        var s = fixtures.createBasicScenario();
        var chat = chatService.startChatSession(s.customer().getSessionId(), "Pierwsza wiadomość");

        ResponseEntity<String> response = restTemplate.exchange(
                url("/api/widget/chat/" + chat.getId() + "/messages"), HttpMethod.POST,
                new HttpEntity<>(Map.of("content", " ", "messageType", "TEXT"),
                        widgetHeaders(s.apiKey().getKeyValue(), s.customer().getSessionId())), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private HttpHeaders widgetHeaders(String apiKey, String customerSession) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.add("X-API-Key", apiKey);
        headers.add("X-Customer-Session", customerSession);
        return headers;
    }
}

