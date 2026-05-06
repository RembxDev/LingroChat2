package pl.lingrochat.core.port;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Port do zarządzania kolejką oczekujących czatów.
 * Implementacja w module infra-redis.
 */
public interface ChatQueueStore {

    /**
     * Dodaje czat do kolejki oczekujących.
     */
    void addToWaitingQueue(Long organizationId, Long chatSessionId,
                           String customerName, String firstMessage, String pageUrl);

    /**
     * Usuwa czat z kolejki oczekujących.
     */
    void removeFromWaitingQueue(Long organizationId, Long chatSessionId);

    /**
     * Zwraca liczbę czatów w kolejce oczekujących.
     */
    long getWaitingCount(Long organizationId);

    /**
     * Zwraca listę oczekujących czatów (najstarsze najpierw).
     */
    List<Map<String, String>> getWaitingChats(Long organizationId, int limit);

    /**
     * Zwraca najstarszy czat z kolejki (bez usuwania).
     */
    Optional<Long> peekOldestWaitingChat(Long organizationId);

    /**
     * Oblicza średni czas oczekiwania w sekundach.
     */
    long getAverageWaitTimeSeconds(Long organizationId);
}
