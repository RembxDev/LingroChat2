package pl.lingrochat.tests.redis;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import pl.lingrochat.core.entity.ChatSession;
import pl.lingrochat.core.entity.enums.ChatStatus;
import pl.lingrochat.core.port.ChatQueueStore;
import pl.lingrochat.core.port.ChatSessionCache;
import pl.lingrochat.core.port.ChatSessionRepository;
import pl.lingrochat.core.port.PresenceStore;
import pl.lingrochat.core.service.ChatService;
import pl.lingrochat.tests.support.AbstractIntegrationTest;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Test integracyjny warstwy Redis: obecność, kolejka, aktywne sesje.
 *
 * Obszar: Redis. Kryterium: zdarzenia/dane są dostępne dla właściwych odbiorców
 * w Redis, a dane trwałe pozostają w PostgreSQL.
 */
@DisplayName("Redis: obecność, kolejka oczekujących, aktywne sesje")
class RedisIntegrationIT extends AbstractIntegrationTest {

    @Autowired private PresenceStore presenceStore;
    @Autowired private ChatQueueStore chatQueueStore;
    @Autowired private ChatSessionCache chatSessionCache;
    @Autowired private ChatService chatService;
    @Autowired private ChatSessionRepository chatSessionRepository;

    @Test
    @DisplayName("PresenceStore: agent online widoczny w liczniku")
    void presenceStore_tracksOnlineAgents() {
        var s = fixtures.createBasicScenario();
        Long orgId = s.organization().getId();
        int initial = presenceStore.getOnlineAgentCount(orgId);

        presenceStore.setAgentOnline(orgId, s.admin().getId(), s.admin().getFullName());

        assertThat(presenceStore.getOnlineAgentCount(orgId)).isEqualTo(initial + 1);

        presenceStore.setAgentOffline(orgId, s.admin().getId());
        assertThat(presenceStore.getOnlineAgentCount(orgId)).isEqualTo(initial);
    }

    @Test
    @DisplayName("Start czatu: sesja w cache (Redis) + w kolejce + trwała w PostgreSQL")
    void startChat_writesToRedisAndPostgres() {
        var s = fixtures.createBasicScenario();

        long initialQueue = chatQueueStore.getWaitingCount(s.organization().getId());
        ChatSession session = chatService.startChatSession(s.customer().getSessionId(), "Hej");

        // Redis: cache aktywnych sesji
        await().atMost(Duration.ofSeconds(2)).untilAsserted(() ->
                assertThat(chatSessionCache.getActiveSession(session.getId())).isPresent()
        );

        // Redis: kolejka oczekujących
        assertThat(chatQueueStore.getWaitingCount(s.organization().getId()))
                .isEqualTo(initialQueue + 1);

        // PostgreSQL: trwałość
        var persisted = chatSessionRepository.findById(session.getId()).orElseThrow();
        assertThat(persisted.getStatus()).isEqualTo(ChatStatus.PENDING);
    }

    @Test
    @DisplayName("Przypisanie agenta usuwa czat z kolejki oczekujących (Redis)")
    void assignAgent_removesFromWaitingQueue() {
        var s = fixtures.createBasicScenario();
        ChatSession session = chatService.startChatSession(s.customer().getSessionId(), "Pomocy");
        long beforeAssign = chatQueueStore.getWaitingCount(s.organization().getId());

        chatService.assignAgent(session.getId(), s.admin().getId());

        await().atMost(Duration.ofSeconds(2)).untilAsserted(() ->
                assertThat(chatQueueStore.getWaitingCount(s.organization().getId()))
                        .isEqualTo(beforeAssign - 1)
        );
    }
}

