package pl.lingrochat.infra.redis.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import pl.lingrochat.core.port.ChatQueueStore;

import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Serwis do zarządzania kolejką oczekujących czatów w Redis.
 * Umożliwia szybki podgląd ile czatów czeka i pobranie najstarszego.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RedisChatQueueService implements ChatQueueStore {

    private final StringRedisTemplate stringRedisTemplate;

    private static final String WAITING_QUEUE_PREFIX = "queue:org:";
    private static final String WAITING_QUEUE_SUFFIX = ":waiting";
    private static final String CHAT_META_PREFIX = "chatmeta:";
    private static final Duration META_TTL = Duration.ofHours(24);

    /**
     * Dodaje czat do kolejki oczekujących.
     */
    @Override
    public void addToWaitingQueue(Long organizationId, Long chatSessionId,
                                   String customerName, String firstMessage, String pageUrl) {
        String queueKey = WAITING_QUEUE_PREFIX + organizationId + WAITING_QUEUE_SUFFIX;
        String metaKey = CHAT_META_PREFIX + chatSessionId;

        // Dodaj do ZSET z timestamp jako score (dla sortowania)
        double score = System.currentTimeMillis();
        stringRedisTemplate.opsForZSet().add(queueKey, chatSessionId.toString(), score);

        // Zapisz metadata czatu
        Map<String, String> meta = new HashMap<>();
        meta.put("chatSessionId", chatSessionId.toString());
        meta.put("customerName", customerName != null ? customerName : "Gość");
        meta.put("firstMessage", firstMessage != null ? truncate(firstMessage, 100) : "");
        meta.put("pageUrl", pageUrl != null ? pageUrl : "");
        meta.put("createdAt", String.valueOf(System.currentTimeMillis()));

        stringRedisTemplate.opsForHash().putAll(metaKey, meta);
        stringRedisTemplate.expire(metaKey, META_TTL);

        log.info("Czat {} dodany do kolejki oczekujących organizacji {}", chatSessionId, organizationId);
    }

    /**
     * Usuwa czat z kolejki oczekujących (np. gdy agent go przejmie).
     */
    @Override
    public void removeFromWaitingQueue(Long organizationId, Long chatSessionId) {
        String queueKey = WAITING_QUEUE_PREFIX + organizationId + WAITING_QUEUE_SUFFIX;
        String metaKey = CHAT_META_PREFIX + chatSessionId;

        stringRedisTemplate.opsForZSet().remove(queueKey, chatSessionId.toString());
        stringRedisTemplate.delete(metaKey);

        log.debug("Czat {} usunięty z kolejki oczekujących", chatSessionId);
    }

    /**
     * Zwraca liczbę czatów w kolejce oczekujących.
     */
    @Override
    public long getWaitingCount(Long organizationId) {
        String queueKey = WAITING_QUEUE_PREFIX + organizationId + WAITING_QUEUE_SUFFIX;
        Long size = stringRedisTemplate.opsForZSet().zCard(queueKey);
        return size != null ? size : 0;
    }

    /**
     * Zwraca listę oczekujących czatów (najstarsze najpierw).
     */
    @Override
    public List<Map<String, String>> getWaitingChats(Long organizationId, int limit) {
        String queueKey = WAITING_QUEUE_PREFIX + organizationId + WAITING_QUEUE_SUFFIX;

        // Pobierz ID czatów posortowane od najstarszego
        Set<String> chatIds = stringRedisTemplate.opsForZSet().range(queueKey, 0, limit - 1);

        if (chatIds == null || chatIds.isEmpty()) {
            return Collections.emptyList();
        }

        return chatIds.stream()
                .map(id -> {
                    String metaKey = CHAT_META_PREFIX + id;
                    Map<Object, Object> entries = stringRedisTemplate.opsForHash().entries(metaKey);
                    Map<String, String> result = new HashMap<>();
                    entries.forEach((k, v) -> result.put(k.toString(), v != null ? v.toString() : ""));
                    return result;
                })
                .filter(map -> !map.isEmpty())
                .collect(Collectors.toList());
    }

    /**
     * Zwraca najstarszy czat z kolejki (bez usuwania).
     */
    @Override
    public Optional<Long> peekOldestWaitingChat(Long organizationId) {
        String queueKey = WAITING_QUEUE_PREFIX + organizationId + WAITING_QUEUE_SUFFIX;
        Set<String> oldest = stringRedisTemplate.opsForZSet().range(queueKey, 0, 0);

        if (oldest == null || oldest.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(Long.parseLong(oldest.iterator().next()));
    }

    /**
     * Oblicza średni czas oczekiwania w kolejce (w sekundach).
     */
    @Override
    public long getAverageWaitTimeSeconds(Long organizationId) {
        String queueKey = WAITING_QUEUE_PREFIX + organizationId + WAITING_QUEUE_SUFFIX;
        Set<String> chatIds = stringRedisTemplate.opsForZSet().range(queueKey, 0, -1);

        if (chatIds == null || chatIds.isEmpty()) {
            return 0;
        }

        long now = System.currentTimeMillis();
        long totalWait = 0;
        int count = 0;

        for (String id : chatIds) {
            Double score = stringRedisTemplate.opsForZSet().score(queueKey, id);
            if (score != null) {
                totalWait += (now - score.longValue());
                count++;
            }
        }

        return count > 0 ? (totalWait / count) / 1000 : 0;
    }

    private String truncate(String text, int maxLength) {
        if (text == null || text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength) + "...";
    }
}
