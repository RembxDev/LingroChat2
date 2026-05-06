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
import pl.lingrochat.core.entity.ChatSession;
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
 * Testy integracyjne REST API dla obsługi czatów po stronie dashboardu agenta.
 *
 * <p>Pokrywają krytyczną ścieżkę: lista czatów -> przypisanie agenta -> wysłanie
 * wiadomości -> historia wiadomości -> dostęp do czatu -> zamknięcie rozmowy.</p>
 */
@DisplayName("REST: obsługa czatów przez agenta")
class ChatRestIT extends AbstractIntegrationTest {

    @Autowired private ChatService chatService;
    @Autowired private ChatSessionRepository chatSessionRepository;
    @Autowired private MessageRepository messageRepository;

    @Test
    @DisplayName("GET /api/chats -> 200 + lista zawiera nowy czat organizacji")
    void listChats_returnsOrganizationChats() {
        var s = fixtures.createBasicScenario();
        ChatSession chat = chatService.startChatSession(s.customer().getSessionId(), "Potrzebuję pomocy");

        ResponseEntity<List> response = restTemplate.exchange(
                url("/api/chats"), HttpMethod.GET, new HttpEntity<>(authHeaders(s.adminJwt())), List.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotEmpty();
        assertThat(response.getBody()).anySatisfy(item ->
                assertThat(((Number) ((Map<?, ?>) item).get("id")).longValue()).isEqualTo(chat.getId())
        );
    }

    @Test
    @DisplayName("POST /api/chats/{id}/assign -> 200 + czat ACTIVE i przypisany agent")
    void assignChat_assignsCurrentAgentAndActivatesSession() {
        var s = fixtures.createBasicScenario();
        ChatSession chat = chatService.startChatSession(s.customer().getSessionId(), "Czy ktoś może pomóc?");

        ResponseEntity<Map> response = restTemplate.exchange(
                url("/api/chats/" + chat.getId() + "/assign"), HttpMethod.POST,
                new HttpEntity<>(authHeaders(s.adminJwt())), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().get("status")).isEqualTo("ACTIVE");

        ChatSession persisted = chatSessionRepository.findByIdWithDetails(chat.getId()).orElseThrow();
        assertThat(persisted.getStatus()).isEqualTo(ChatStatus.ACTIVE);
        assertThat(persisted.getAssignedAgent().getId()).isEqualTo(s.admin().getId());
    }

    @Test
    @DisplayName("POST i GET /api/chats/{id}/messages -> zapis i odczyt historii")
    void sendAgentMessage_persistsAndIsVisibleInHistory() {
        var s = fixtures.createBasicScenario();
        ChatSession chat = chatService.startChatSession(s.customer().getSessionId(), "Pierwsza wiadomość klienta");

        Map<String, String> body = Map.of(
                "content", "Dzień dobry, już sprawdzam.",
                "messageType", "TEXT"
        );

        ResponseEntity<Map> sendResponse = restTemplate.exchange(
                url("/api/chats/" + chat.getId() + "/messages"), HttpMethod.POST,
                new HttpEntity<>(body, jsonAuthHeaders(s.adminJwt())), Map.class);

        assertThat(sendResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(sendResponse.getBody().get("content")).isEqualTo("Dzień dobry, już sprawdzam.");
        assertThat(sendResponse.getBody().get("senderType")).isEqualTo("AGENT");

        ResponseEntity<List> historyResponse = restTemplate.exchange(
                url("/api/chats/" + chat.getId() + "/messages"), HttpMethod.GET,
                new HttpEntity<>(authHeaders(s.adminJwt())), List.class);

        assertThat(historyResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(historyResponse.getBody()).hasSize(2);
        assertThat(historyResponse.getBody()).anySatisfy(item ->
                assertThat(((Map<?, ?>) item).get("content")).isEqualTo("Pierwsza wiadomość klienta")
        );
        assertThat(historyResponse.getBody()).anySatisfy(item ->
                assertThat(((Map<?, ?>) item).get("content")).isEqualTo("Dzień dobry, już sprawdzam.")
        );

        var persistedMessages = messageRepository.findByChatSessionIdOrderByCreatedAtAsc(chat.getId());
        assertThat(persistedMessages).hasSize(2);
        assertThat(persistedMessages.get(1).getSenderType()).isEqualTo(SenderType.AGENT);
    }

    @Test
    @DisplayName("GET /api/chats/{id}/access -> właściciel pisze, inny agent tylko odczyt")
    void accessInfo_distinguishesAssignedAgentFromOtherAgent() {
        var s = fixtures.createBasicScenario();
        var otherAgent = fixtures.createAgentAccountFor(s.organization().getId());
        ChatSession chat = chatService.startChatSession(s.customer().getSessionId(), "Hej");
        chatService.assignAgent(chat.getId(), s.admin().getId());

        ResponseEntity<Map> ownerResponse = restTemplate.exchange(
                url("/api/chats/" + chat.getId() + "/access"), HttpMethod.GET,
                new HttpEntity<>(authHeaders(s.adminJwt())), Map.class);

        ResponseEntity<Map> otherResponse = restTemplate.exchange(
                url("/api/chats/" + chat.getId() + "/access"), HttpMethod.GET,
                new HttpEntity<>(authHeaders(otherAgent.jwt())), Map.class);

        assertThat(ownerResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(ownerResponse.getBody().get("canWrite")).isEqualTo(Boolean.TRUE);
        assertThat(ownerResponse.getBody().get("readOnly")).isEqualTo(Boolean.FALSE);

        assertThat(otherResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(otherResponse.getBody().get("canWrite")).isEqualTo(Boolean.FALSE);
        assertThat(otherResponse.getBody().get("readOnly")).isEqualTo(Boolean.TRUE);
        assertThat(((Number) otherResponse.getBody().get("assignedAgentId")).longValue()).isEqualTo(s.admin().getId());
    }

    @Test
    @DisplayName("POST /api/chats/{id}/messages jako inny agent -> 403")
    void sendAgentMessage_byAnotherAgent_returns403() {
        var s = fixtures.createBasicScenario();
        var otherAgent = fixtures.createAgentAccountFor(s.organization().getId());
        ChatSession chat = chatService.startChatSession(s.customer().getSessionId(), "Hej");
        chatService.assignAgent(chat.getId(), s.admin().getId());

        Map<String, String> body = Map.of("content", "Próbuję przejąć rozmowę", "messageType", "TEXT");

        ResponseEntity<String> response = restTemplate.exchange(
                url("/api/chats/" + chat.getId() + "/messages"), HttpMethod.POST,
                new HttpEntity<>(body, jsonAuthHeaders(otherAgent.jwt())), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("POST /api/chats/{id}/messages z pustą treścią -> 400")
    void sendAgentMessage_withBlankContent_returns400() {
        var s = fixtures.createBasicScenario();
        ChatSession chat = chatService.startChatSession(s.customer().getSessionId(), "Hej");

        Map<String, String> body = Map.of("content", "   ", "messageType", "TEXT");

        ResponseEntity<String> response = restTemplate.exchange(
                url("/api/chats/" + chat.getId() + "/messages"), HttpMethod.POST,
                new HttpEntity<>(body, jsonAuthHeaders(s.adminJwt())), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    @DisplayName("POST /api/chats/{id}/close -> 200 + CLOSED + wiadomość systemowa")
    void closeChat_closesSessionAndAddsSystemMessage() {
        var s = fixtures.createBasicScenario();
        ChatSession chat = chatService.startChatSession(s.customer().getSessionId(), "Proszę o pomoc");
        chatService.assignAgent(chat.getId(), s.admin().getId());

        ResponseEntity<Void> response = restTemplate.exchange(
                url("/api/chats/" + chat.getId() + "/close"), HttpMethod.POST,
                new HttpEntity<>(authHeaders(s.adminJwt())), Void.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);

        ChatSession persisted = chatSessionRepository.findByIdWithDetails(chat.getId()).orElseThrow();
        assertThat(persisted.getStatus()).isEqualTo(ChatStatus.CLOSED);
        assertThat(persisted.getEndedAt()).isNotNull();

        var messages = messageRepository.findByChatSessionIdOrderByCreatedAtAsc(chat.getId());
        assertThat(messages).anySatisfy(message -> {
            assertThat(message.getSenderType()).isEqualTo(SenderType.SYSTEM);
            assertThat(message.getContent()).contains("zakonczony");
        });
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

