package pl.lingrochat.tests.websocket;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.converter.JacksonJsonMessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import pl.lingrochat.core.entity.ChatSession;
import pl.lingrochat.core.service.ChatService;
import pl.lingrochat.tests.support.AbstractIntegrationTest;

import java.lang.reflect.Type;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test integracyjny WebSocket/STOMP.
 *
 * Obszar: WebSocket. Kryterium: subskrybent kanału (organizacji / czatu) otrzymuje
 * zdarzenia NEW_CHAT, AGENT_JOINED, NEW_MESSAGE i TYPING w przyjętym limicie czasu (2s).
 */
@DisplayName("WebSocket: zdarzenia STOMP w limicie czasu")
class WebSocketEventsIT extends AbstractIntegrationTest {

    private static final int TIMEOUT_SECONDS = 2;

    @Autowired private ChatService chatService;


    @Test
    @DisplayName("Subskrybent /topic/organization.{id}.chats otrzymuje NEW_CHAT po starcie sesji")
    void newChatEvent_isDeliveredOnOrganizationChannel() throws Exception {
        var s = fixtures.createBasicScenario();

        WebSocketStompClient client = stompClient();
        StompSession session = connectAuthenticated(client, s.adminJwt());

        BlockingQueue<Map<String, Object>> events = new LinkedBlockingQueue<>();
        session.subscribe("/topic/organization." + s.organization().getId() + ".chats", frameHandler(events));

        // Daj brokerowi chwilę na zarejestrowanie subskrypcji
        Thread.sleep(200);

        // Wyzwól zdarzenie domenowe
        chatService.startChatSession(s.customer().getSessionId(), "Pierwsza wiadomość");

        Map<String, Object> event = events.poll(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        assertThat(event).as("brak NEW_CHAT w %ss", TIMEOUT_SECONDS).isNotNull();
        assertThat(event).containsEntry("action", "NEW_CHAT");
        assertThat(event).containsKey("chatSessionId");

        session.disconnect();
    }

    @Test
    @DisplayName("Subskrybent /topic/chat.{id} otrzymuje AGENT_JOINED i NEW_MESSAGE")
    void agentJoinedAndNewMessage_areDeliveredOnChatChannel() throws Exception {
        var s = fixtures.createBasicScenario();

        // Najpierw utwórz sesję czatu (PENDING)
        ChatSession chat = chatService.startChatSession(s.customer().getSessionId(), "Hej");

        WebSocketStompClient client = stompClient();
        StompSession session = connectAuthenticated(client, s.adminJwt());

        BlockingQueue<Map<String, Object>> events = new LinkedBlockingQueue<>();
        session.subscribe("/topic/chat." + chat.getId(), frameHandler(events));

        Thread.sleep(200);

        // Agent wysyła wiadomość -> emituje AGENT_JOINED + NEW_MESSAGE
        chatService.sendAgentMessage(chat.getId(), s.admin().getId(), "Witam, pomogę.", "TEXT");

        // Powinniśmy dostać 2 ramki w limicie czasu
        Map<String, Object> first = events.poll(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        Map<String, Object> second = events.poll(TIMEOUT_SECONDS, TimeUnit.SECONDS);

        assertThat(first).isNotNull();
        assertThat(second).isNotNull();
        assertThat(java.util.List.of(first.get("action"), second.get("action")))
                .containsExactlyInAnyOrder("AGENT_JOINED", "NEW_MESSAGE");

        session.disconnect();
    }

    // ---------- helpery ----------

    private WebSocketStompClient stompClient() {
        WebSocketStompClient client = new WebSocketStompClient(new StandardWebSocketClient());
        
        client.setMessageConverter(new JacksonJsonMessageConverter());
        return client;
    }

    private StompSession connectAuthenticated(WebSocketStompClient client, String jwt) throws Exception {
        WebSocketHttpHeaders wsHeaders = new WebSocketHttpHeaders();
        wsHeaders.add("Origin", "http://localhost:5173");

        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.add("Authorization", "Bearer " + jwt);

        return client.connectAsync(
                "ws://localhost:" + port + "/ws",
                wsHeaders,
                connectHeaders,
                new StompSessionHandlerAdapter() {}
        ).get(5, TimeUnit.SECONDS);
    }

    @SuppressWarnings("unchecked")
    private StompFrameHandler frameHandler(BlockingQueue<Map<String, Object>> sink) {
        return new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return Map.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                if (payload instanceof Map<?, ?> m) {
                    sink.add((Map<String, Object>) m);
                }
            }
        };
    }
}

