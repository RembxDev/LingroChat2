package pl.lingrochat.core.port;

import java.util.Optional;

/**
 * Port do zarządzania distributed locks.
 * Implementacja w module infra-redis.
 */
public interface DistributedLockStore {

    /**
     * Próbuje uzyskać lock na czat dla agenta.
     * @return true jeśli lock uzyskany, false jeśli zajęty
     */
    boolean tryLockChat(Long chatSessionId, Long agentId);

    /**
     * Zwalnia lock (tylko jeśli trzyma go podany agent).
     */
    boolean unlockChat(Long chatSessionId, Long agentId);

    /**
     * Sprawdza czy czat jest zablokowany.
     */
    boolean isChatLocked(Long chatSessionId);

    /**
     * Zwraca ID agenta trzymającego lock.
     */
    Optional<Long> getLockHolder(Long chatSessionId);
}
