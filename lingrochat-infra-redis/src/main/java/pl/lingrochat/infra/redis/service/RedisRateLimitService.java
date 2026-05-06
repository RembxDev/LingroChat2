package pl.lingrochat.infra.redis.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * Rate Limiting service używający Redis.
 * Chroni przed nadużyciami i spamem w publicznym API widgetu.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RedisRateLimitService {

    private final StringRedisTemplate stringRedisTemplate;

    private static final String RATE_LIMIT_PREFIX = "rl:";

    // Limity
    private static final int WIDGET_INIT_LIMIT = 20;      // max 20 inicjalizacji na minutę
    private static final int MESSAGE_LIMIT = 60;           // max 60 wiadomości na minutę
    private static final int TYPING_LIMIT = 120;           // max 120 typing events na minutę
    private static final int LOGIN_LIMIT = 5;              // max 5 prób logowania na minutę per IP
    private static final int REGISTER_LIMIT = 3;           // max 3 rejestracje na minutę per IP
    private static final Duration RATE_LIMIT_WINDOW = Duration.ofMinutes(1);
    private static final Duration LOGIN_BLOCK_WINDOW = Duration.ofMinutes(15);  // blokada po przekroczeniu

    /**
     * Sprawdza i inkrementuje licznik dla widget init.
     * @return true jeśli dozwolone, false jeśli przekroczono limit
     */
    public boolean allowWidgetInit(String ipAddress) {
        return checkRateLimit("init:ip:" + ipAddress, WIDGET_INIT_LIMIT);
    }

    /**
     * Sprawdza i inkrementuje licznik dla wysyłania wiadomości.
     * @return true jeśli dozwolone, false jeśli przekroczono limit
     */
    public boolean allowMessage(String sessionId) {
        return checkRateLimit("msg:session:" + sessionId, MESSAGE_LIMIT);
    }

    /**
     * Sprawdza i inkrementuje licznik dla typing events.
     * @return true jeśli dozwolone, false jeśli przekroczono limit
     */
    public boolean allowTyping(String sessionId) {
        return checkRateLimit("typing:session:" + sessionId, TYPING_LIMIT);
    }

    /**
     * Sprawdza rate limit dla prób logowania.
     * Po przekroczeniu limitu blokuje na 15 minut.
     * @return true jeśli dozwolone, false jeśli zablokowane
     */
    public boolean allowLogin(String ipAddress) {
        String blockKey = RATE_LIMIT_PREFIX + "login:blocked:" + ipAddress;


        if (Boolean.TRUE.equals(stringRedisTemplate.hasKey(blockKey))) {
            log.warn("Login blocked for IP: {} (too many attempts)", ipAddress);
            return false;
        }

        String key = "login:ip:" + ipAddress;
        boolean allowed = checkRateLimit(key, LOGIN_LIMIT);

        if (!allowed) {

            stringRedisTemplate.opsForValue().set(blockKey, "blocked", LOGIN_BLOCK_WINDOW);
            log.warn("IP {} blocked for {} minutes due to too many login attempts",
                    ipAddress, LOGIN_BLOCK_WINDOW.toMinutes());
        }

        return allowed;
    }

    /**
     * Sprawdza rate limit dla rejestracji.
     * @return true jeśli dozwolone, false jeśli przekroczono limit
     */
    public boolean allowRegister(String ipAddress) {
        return checkRateLimit("register:ip:" + ipAddress, REGISTER_LIMIT);
    }

    /**
     * Resetuje blokadę logowania dla IP (np. po udanym logowaniu przez admina).
     */
    public void resetLoginBlock(String ipAddress) {
        String blockKey = RATE_LIMIT_PREFIX + "login:blocked:" + ipAddress;
        String limitKey = RATE_LIMIT_PREFIX + "login:ip:" + ipAddress;
        stringRedisTemplate.delete(blockKey);
        stringRedisTemplate.delete(limitKey);
    }

    /**
     * Pobiera pozostały czas blokady logowania.
     * @return sekundy do odblokowania lub 0 jeśli nie zablokowane
     */
    public long getLoginBlockTTL(String ipAddress) {
        String blockKey = RATE_LIMIT_PREFIX + "login:blocked:" + ipAddress;
        Long ttl = stringRedisTemplate.getExpire(blockKey, TimeUnit.SECONDS);
        return ttl != null && ttl > 0 ? ttl : 0;
    }

    /**
     * Sprawdza rate limit używając INCR + TTL (sliding window counter).
     */
    private boolean checkRateLimit(String key, int maxRequests) {
        String fullKey = RATE_LIMIT_PREFIX + key;

        try {
            Long currentCount = stringRedisTemplate.opsForValue().increment(fullKey);

            if (currentCount == null) {
                return false;
            }


            if (currentCount == 1) {
                stringRedisTemplate.expire(fullKey, RATE_LIMIT_WINDOW);
            }

            if (currentCount > maxRequests) {
                log.warn("Rate limit exceeded for key: {}, count: {}, limit: {}",
                        fullKey, currentCount, maxRequests);
                return false;
            }

            return true;
        } catch (Exception e) {
            log.error("Error checking rate limit for key: {}", fullKey, e);
            return true;
        }
    }

    /**
     * Pobiera aktualny licznik dla danego klucza.
     */
    public int getCurrentCount(String key) {
        String fullKey = RATE_LIMIT_PREFIX + key;
        String value = stringRedisTemplate.opsForValue().get(fullKey);
        return value != null ? Integer.parseInt(value) : 0;
    }

    /**
     * Resetuje licznik (np. dla testów lub manualnego resetu).
     */
    public void resetLimit(String key) {
        String fullKey = RATE_LIMIT_PREFIX + key;
        stringRedisTemplate.delete(fullKey);
    }

    /**
     * Pobiera pozostały czas do resetu limitu.
     */
    public long getTimeToReset(String key) {
        String fullKey = RATE_LIMIT_PREFIX + key;
        Long ttl = stringRedisTemplate.getExpire(fullKey, TimeUnit.SECONDS);
        return ttl != null ? ttl : 0;
    }
}
