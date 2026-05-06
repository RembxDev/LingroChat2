package pl.lingrochat.infra.redis.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import pl.lingrochat.core.port.DistributedLockStore;

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * Serwis do zarządzania distributed locks w Redis.
 * Używany głównie do atomowego przejmowania czatów przez agentów,
 * aby uniknąć race condition gdy dwóch agentów kliknie jednocześnie.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RedisLockService implements DistributedLockStore {

    private final StringRedisTemplate stringRedisTemplate;

    private static final String CHAT_LOCK_PREFIX = "lock:chat:";
    private static final Duration DEFAULT_LOCK_TTL = Duration.ofSeconds(10);

    /**
     * Próbuje zablokować czat dla agenta (atomic SET NX EX).
     *
     * @param chatSessionId ID sesji czatu
     * @param agentId ID agenta próbującego przejąć czat
     * @return true jeśli lock został uzyskany, false jeśli czat jest już zablokowany
     */
    @Override
    public boolean tryLockChat(Long chatSessionId, Long agentId) {
        String lockKey = CHAT_LOCK_PREFIX + chatSessionId;
        String agentIdStr = agentId.toString();

        Boolean acquired = stringRedisTemplate.opsForValue()
                .setIfAbsent(lockKey, agentIdStr, DEFAULT_LOCK_TTL);

        if (Boolean.TRUE.equals(acquired)) {
            log.info("Agent {} uzyskał lock na czat {}", agentId, chatSessionId);
            return true;
        }

        String currentHolder = stringRedisTemplate.opsForValue().get(lockKey);
        if (agentIdStr.equals(currentHolder)) {

            stringRedisTemplate.expire(lockKey, DEFAULT_LOCK_TTL);
            log.debug("Agent {} już posiada lock na czat {}, odświeżono TTL", agentId, chatSessionId);
            return true;
        }

        log.warn("Agent {} nie mógł uzyskać locka na czat {} - zajęty przez agenta {}",
                agentId, chatSessionId, currentHolder);
        return false;
    }

    /**
     * Zwalnia lock na czat.
     * Lock jest zwalniany tylko jeśli trzyma go podany agent.
     */
    @Override
    public boolean unlockChat(Long chatSessionId, Long agentId) {
        String lockKey = CHAT_LOCK_PREFIX + chatSessionId;
        String currentHolder = stringRedisTemplate.opsForValue().get(lockKey);

        if (currentHolder == null) {
            return true;
        }

        if (agentId.toString().equals(currentHolder)) {
            stringRedisTemplate.delete(lockKey);
            log.debug("Agent {} zwolnił lock na czat {}", agentId, chatSessionId);
            return true;
        }

        log.warn("Agent {} próbował zwolnić lock na czat {}, ale trzyma go agent {}",
                agentId, chatSessionId, currentHolder);
        return false;
    }

    /**
     * Sprawdza czy czat jest zablokowany.
     */
    @Override
    public boolean isChatLocked(Long chatSessionId) {
        String lockKey = CHAT_LOCK_PREFIX + chatSessionId;
        return Boolean.TRUE.equals(stringRedisTemplate.hasKey(lockKey));
    }

    /**
     * Sprawdza kto aktualnie trzyma lock na czat.
     */
    @Override
    public Optional<Long> getLockHolder(Long chatSessionId) {
        String lockKey = CHAT_LOCK_PREFIX + chatSessionId;
        String holder = stringRedisTemplate.opsForValue().get(lockKey);

        if (holder == null) {
            return Optional.empty();
        }

        try {
            return Optional.of(Long.parseLong(holder));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    /**
     * Pobiera pozostały czas locka w sekundach.
     */
    public long getLockTTL(Long chatSessionId) {
        String lockKey = CHAT_LOCK_PREFIX + chatSessionId;
        Long ttl = stringRedisTemplate.getExpire(lockKey, TimeUnit.SECONDS);
        return ttl != null ? ttl : 0;
    }

    /**
     * Wymusza zwolnienie locka (tylko dla adminów w sytuacjach awaryjnych).
     */
    public void forceUnlock(Long chatSessionId) {
        String lockKey = CHAT_LOCK_PREFIX + chatSessionId;
        stringRedisTemplate.delete(lockKey);
        log.warn("Force unlock na czat {}", chatSessionId);
    }
}
