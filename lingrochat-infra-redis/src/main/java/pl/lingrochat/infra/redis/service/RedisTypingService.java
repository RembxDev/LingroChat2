package pl.lingrochat.infra.redis.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Serwis do zarządzania wskaźnikami pisania (typing indicators) w Redis.
 * Używa osobnych kluczy z krótkim TTL (5s) zamiast przechowywania w obiekcie sesji.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RedisTypingService {

    private final StringRedisTemplate stringRedisTemplate;

    private static final String TYPING_PREFIX = "typing:";
    private static final Duration TYPING_TTL = Duration.ofSeconds(5);

    /**
     * Ustawia status pisania klienta z podglądem tekstu.
     */
    public void setCustomerTyping(Long chatSessionId, String customerName, String previewText) {
        String key = TYPING_PREFIX + chatSessionId + ":customer";

        if (previewText == null || previewText.isEmpty()) {
            stringRedisTemplate.delete(key);
            return;
        }


        Map<String, String> data = new HashMap<>();
        data.put("name", customerName != null ? customerName : "Klient");
        data.put("preview", truncate(previewText, 200));
        data.put("timestamp", String.valueOf(System.currentTimeMillis()));

        stringRedisTemplate.opsForHash().putAll(key, data);
        stringRedisTemplate.expire(key, TYPING_TTL);
    }

    /**
     * Ustawia status pisania agenta.
     */
    public void setAgentTyping(Long chatSessionId, Long agentId, String agentName, boolean isTyping) {
        String key = TYPING_PREFIX + chatSessionId + ":agent";

        if (!isTyping) {
            stringRedisTemplate.delete(key);
            return;
        }

        Map<String, String> data = new HashMap<>();
        data.put("agentId", agentId.toString());
        data.put("name", agentName != null ? agentName : "Agent");
        data.put("timestamp", String.valueOf(System.currentTimeMillis()));

        stringRedisTemplate.opsForHash().putAll(key, data);
        stringRedisTemplate.expire(key, TYPING_TTL);
    }

    /**
     * Sprawdza czy klient pisze i zwraca podgląd tekstu.
     */
    public Optional<TypingInfo> getCustomerTyping(Long chatSessionId) {
        String key = TYPING_PREFIX + chatSessionId + ":customer";
        Map<Object, Object> data = stringRedisTemplate.opsForHash().entries(key);

        if (data.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(new TypingInfo(
                null,
                getStringValue(data, "name"),
                getStringValue(data, "preview"),
                getLongValue(data, "timestamp")
        ));
    }

    /**
     * Sprawdza czy agent pisze.
     */
    public Optional<TypingInfo> getAgentTyping(Long chatSessionId) {
        String key = TYPING_PREFIX + chatSessionId + ":agent";
        Map<Object, Object> data = stringRedisTemplate.opsForHash().entries(key);

        if (data.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(new TypingInfo(
                getLongValue(data, "agentId"),
                getStringValue(data, "name"),
                null, // Agent nie wysyła podglądu tekstu
                getLongValue(data, "timestamp")
        ));
    }

    /**
     * Czyści wszystkie wskaźniki pisania dla czatu.
     */
    public void clearTyping(Long chatSessionId) {
        stringRedisTemplate.delete(TYPING_PREFIX + chatSessionId + ":customer");
        stringRedisTemplate.delete(TYPING_PREFIX + chatSessionId + ":agent");
    }

    /**
     * Sprawdza czy ktokolwiek pisze w danym czacie.
     */
    public boolean isAnyoneTyping(Long chatSessionId) {
        return getCustomerTyping(chatSessionId).isPresent() ||
               getAgentTyping(chatSessionId).isPresent();
    }

    private String truncate(String text, int maxLength) {
        if (text == null || text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength);
    }

    private String getStringValue(Map<Object, Object> data, String key) {
        Object value = data.get(key);
        return value != null ? value.toString() : null;
    }

    private Long getLongValue(Map<Object, Object> data, String key) {
        Object value = data.get(key);
        if (value == null) return null;
        try {
            return Long.parseLong(value.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Rekord z informacjami o osobie piszącej.
     */
    public record TypingInfo(
            Long userId,
            String name,
            String preview,
            Long timestamp
    ) {}
}
