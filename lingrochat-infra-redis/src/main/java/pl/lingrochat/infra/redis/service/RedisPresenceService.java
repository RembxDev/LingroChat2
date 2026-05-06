package pl.lingrochat.infra.redis.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import pl.lingrochat.core.port.PresenceStore;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Implementacja PresenceStore używająca Redis
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RedisPresenceService implements PresenceStore {

    private final RedisTemplate<String, Object> redisTemplate;
    private final StringRedisTemplate stringRedisTemplate;

    private static final String ONLINE_AGENTS_PREFIX = "presence:agents:";
    private static final String ONLINE_CUSTOMERS_PREFIX = "presence:customers:";
    private static final String AGENT_STATUS_PREFIX = "status:agent:";
    private static final String HEARTBEAT_PREFIX = "heartbeat:";
    private static final Duration PRESENCE_TTL = Duration.ofMinutes(5);

    @Override
    public void setAgentOnline(Long organizationId, Long agentId, String agentName) {
        String orgKey = ONLINE_AGENTS_PREFIX + organizationId;
        String statusKey = AGENT_STATUS_PREFIX + agentId;
        String heartbeatKey = HEARTBEAT_PREFIX + "agent:" + agentId;

        Map<String, String> agentInfo = new HashMap<>();
        agentInfo.put("id", agentId.toString());
        agentInfo.put("name", agentName);
        agentInfo.put("status", AgentStatus.ONLINE.name());
        agentInfo.put("lastSeen", LocalDateTime.now().toString());

        redisTemplate.opsForHash().putAll(statusKey, agentInfo);
        redisTemplate.expire(statusKey, PRESENCE_TTL);

        stringRedisTemplate.opsForSet().add(orgKey, agentId.toString());
        stringRedisTemplate.expire(orgKey, PRESENCE_TTL);

        stringRedisTemplate.opsForValue().set(heartbeatKey, LocalDateTime.now().toString(), PRESENCE_TTL);

        log.info("Agent {} ({}) jest teraz online w organizacji {}", agentName, agentId, organizationId);
    }

    @Override
    public void setAgentOffline(Long organizationId, Long agentId) {
        String orgKey = ONLINE_AGENTS_PREFIX + organizationId;
        String statusKey = AGENT_STATUS_PREFIX + agentId;
        String heartbeatKey = HEARTBEAT_PREFIX + "agent:" + agentId;

        stringRedisTemplate.opsForSet().remove(orgKey, agentId.toString());
        redisTemplate.delete(statusKey);
        stringRedisTemplate.delete(heartbeatKey);

        log.info("Agent {} jest teraz offline w organizacji {}", agentId, organizationId);
    }

    @Override
    public void setAgentStatus(Long agentId, AgentStatus status) {
        String statusKey = AGENT_STATUS_PREFIX + agentId;
        redisTemplate.opsForHash().put(statusKey, "status", status.name());
        redisTemplate.opsForHash().put(statusKey, "lastSeen", LocalDateTime.now().toString());
        redisTemplate.expire(statusKey, PRESENCE_TTL);
    }

    @Override
    public List<Map<String, String>> getOnlineAgents(Long organizationId) {
        String orgKey = ONLINE_AGENTS_PREFIX + organizationId;
        Set<String> agentIds = stringRedisTemplate.opsForSet().members(orgKey);

        if (agentIds == null || agentIds.isEmpty()) {
            return Collections.emptyList();
        }

        return agentIds.stream()
                .map(id -> {
                    String statusKey = AGENT_STATUS_PREFIX + id;
                    Map<Object, Object> entries = redisTemplate.opsForHash().entries(statusKey);
                    Map<String, String> result = new HashMap<>();
                    entries.forEach((k, v) -> result.put(k.toString(), v.toString()));
                    return result;
                })
                .filter(map -> !map.isEmpty())
                .collect(Collectors.toList());
    }

    @Override
    public int getOnlineAgentCount(Long organizationId) {
        String orgKey = ONLINE_AGENTS_PREFIX + organizationId;
        Long size = stringRedisTemplate.opsForSet().size(orgKey);
        return size != null ? size.intValue() : 0;
    }

    @Override
    public void setCustomerOnline(Long organizationId, String customerSessionId) {
        String orgKey = ONLINE_CUSTOMERS_PREFIX + organizationId;
        String heartbeatKey = HEARTBEAT_PREFIX + "customer:" + customerSessionId;

        stringRedisTemplate.opsForSet().add(orgKey, customerSessionId);
        stringRedisTemplate.expire(orgKey, PRESENCE_TTL);
        stringRedisTemplate.opsForValue().set(heartbeatKey, LocalDateTime.now().toString(), PRESENCE_TTL);
    }

    @Override
    public void setCustomerOffline(Long organizationId, String customerSessionId) {
        String orgKey = ONLINE_CUSTOMERS_PREFIX + organizationId;
        String heartbeatKey = HEARTBEAT_PREFIX + "customer:" + customerSessionId;

        stringRedisTemplate.opsForSet().remove(orgKey, customerSessionId);
        stringRedisTemplate.delete(heartbeatKey);
    }

    @Override
    public int getOnlineCustomerCount(Long organizationId) {
        String orgKey = ONLINE_CUSTOMERS_PREFIX + organizationId;
        Long size = stringRedisTemplate.opsForSet().size(orgKey);
        return size != null ? size.intValue() : 0;
    }

    @Override
    public void refreshAgentHeartbeat(Long agentId) {
        String heartbeatKey = HEARTBEAT_PREFIX + "agent:" + agentId;
        String statusKey = AGENT_STATUS_PREFIX + agentId;

        stringRedisTemplate.opsForValue().set(heartbeatKey, LocalDateTime.now().toString(), PRESENCE_TTL);
        redisTemplate.expire(statusKey, PRESENCE_TTL);
    }

    @Scheduled(fixedRate = 60000)
    public void cleanupStalePresence() {
        log.debug("Czyszczenie nieaktywnych sesji presence...");

        Set<String> orgKeys = stringRedisTemplate.keys(ONLINE_AGENTS_PREFIX + "*");
        if (orgKeys == null || orgKeys.isEmpty()) {
            return;
        }

        for (String orgKey : orgKeys) {
            Set<String> agentIds = stringRedisTemplate.opsForSet().members(orgKey);
            if (agentIds == null) continue;

            for (String agentId : agentIds) {
                String statusKey = AGENT_STATUS_PREFIX + agentId;
                Boolean exists = redisTemplate.hasKey(statusKey);
                if (exists == null || !exists) {
                    stringRedisTemplate.opsForSet().remove(orgKey, agentId);
                    log.info("Usunięto nieaktywnego agenta {} z organizacji", agentId);
                }
            }
        }
    }
}
