package pl.lingrochat.infra.redis.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import pl.lingrochat.core.entity.ChatSession;
import pl.lingrochat.core.entity.enums.ChatStatus;
import pl.lingrochat.core.port.ChatSessionCache;
import pl.lingrochat.infra.redis.model.RedisActiveChatSession;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class RedisChatSessionService implements ChatSessionCache {

    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper redisObjectMapper;

    private static final String ACTIVE_SESSIONS_KEY = "chat:active_sessions";
    private static final String SESSION_KEY_PREFIX = "chat:session:";
    private static final String ORG_SESSIONS_KEY_PREFIX = "chat:org:";
    private static final String CUSTOMER_SESSION_KEY_PREFIX = "chat:customer:";
    private static final Duration SESSION_TTL = Duration.ofHours(24);

    @Override
    public void registerActiveSession(ChatSession chatSession) {
        RedisActiveChatSession redisSession = RedisActiveChatSession.builder()
                .chatSessionId(chatSession.getId())
                .organizationId(chatSession.getOrganization().getId())
                .customerId(chatSession.getCustomer().getId())
                .customerSessionId(chatSession.getCustomer().getSessionId())
                .customerDisplayName(chatSession.getCustomer().getDisplayName())
                .assignedAgentId(chatSession.getAssignedAgent() != null ? chatSession.getAssignedAgent().getId() : null)
                .assignedAgentName(chatSession.getAssignedAgent() != null ? chatSession.getAssignedAgent().getFullName() : null)
                .status(chatSession.getStatus())
                .startedAt(chatSession.getStartedAt())
                .lastActivityAt(LocalDateTime.now())
                .pageUrl(chatSession.getCustomer().getPageUrl())
                .build();

        saveSession(redisSession);
        log.info("Zarejestrowano aktywna sesje czatu: {}", chatSession.getId());
    }

    private void saveSession(RedisActiveChatSession session) {
        String sessionKey = SESSION_KEY_PREFIX + session.getChatSessionId();
        String orgKey = ORG_SESSIONS_KEY_PREFIX + session.getOrganizationId();
        String customerKey = CUSTOMER_SESSION_KEY_PREFIX + session.getCustomerSessionId();

        redisTemplate.opsForValue().set(sessionKey, session, SESSION_TTL);
        redisTemplate.opsForSet().add(orgKey, session.getChatSessionId().toString());
        redisTemplate.expire(orgKey, SESSION_TTL);
        redisTemplate.opsForValue().set(customerKey, session.getChatSessionId().toString(), SESSION_TTL);
        redisTemplate.opsForSet().add(ACTIVE_SESSIONS_KEY, session.getChatSessionId().toString());
    }

    @Override
    public Optional<ActiveChatSession> getActiveSession(Long chatSessionId) {
        String sessionKey = SESSION_KEY_PREFIX + chatSessionId;
        Object session = redisTemplate.opsForValue().get(sessionKey);
        log.debug("Getting session {} from Redis, result type: {}", chatSessionId,
                session != null ? session.getClass().getName() : "null");

        if (session instanceof RedisActiveChatSession redis) {
            return Optional.of(mapToActiveChatSession(redis));
        }


        if (session instanceof Map) {
            try {
                RedisActiveChatSession redis = redisObjectMapper.convertValue(session, RedisActiveChatSession.class);
                log.debug("Converted LinkedHashMap to RedisActiveChatSession for session {}", chatSessionId);
                return Optional.of(mapToActiveChatSession(redis));
            } catch (Exception e) {
                log.error("Failed to convert session {} from Map: {}", chatSessionId, e.getMessage());
            }
        }

        if (session != null) {
            log.warn("Session {} found but wrong type: {}", chatSessionId, session.getClass().getName());
        }
        return Optional.empty();
    }

    @Override
    public Optional<Long> getActiveChatSessionByCustomer(String customerSessionId) {
        String customerKey = CUSTOMER_SESSION_KEY_PREFIX + customerSessionId;
        Object chatSessionId = redisTemplate.opsForValue().get(customerKey);
        if (chatSessionId != null) {
            return Optional.of(Long.parseLong(chatSessionId.toString()));
        }
        return Optional.empty();
    }

    @Override
    public List<ActiveChatSession> getActiveSessionsForOrganization(Long organizationId) {
        String orgKey = ORG_SESSIONS_KEY_PREFIX + organizationId;
        Set<Object> sessionIds = redisTemplate.opsForSet().members(orgKey);

        if (sessionIds == null || sessionIds.isEmpty()) {
            return Collections.emptyList();
        }

        return sessionIds.stream()
                .map(id -> {
                    String sessionKey = SESSION_KEY_PREFIX + id;
                    return redisTemplate.opsForValue().get(sessionKey);
                })
                .map(this::convertToRedisSession)
                .filter(Optional::isPresent)
                .map(opt -> mapToActiveChatSession(opt.get()))
                .collect(Collectors.toList());
    }

    /**
     * Konwertuje obiekt z Redis na RedisActiveChatSession.
     * Obsługuje zarówno bezpośredni typ jak i LinkedHashMap z deserializacji Jackson.
     */
    private Optional<RedisActiveChatSession> convertToRedisSession(Object session) {
        if (session instanceof RedisActiveChatSession redis) {
            return Optional.of(redis);
        }
        if (session instanceof Map) {
            try {
                return Optional.of(redisObjectMapper.convertValue(session, RedisActiveChatSession.class));
            } catch (Exception e) {
                log.error("Failed to convert session from Map: {}", e.getMessage());
            }
        }
        return Optional.empty();
    }

    @Override
    public int getActiveSessionCount(Long organizationId) {
        String orgKey = ORG_SESSIONS_KEY_PREFIX + organizationId;
        Long size = redisTemplate.opsForSet().size(orgKey);
        return size != null ? size.intValue() : 0;
    }

    @Override
    public void updateLastActivity(Long chatSessionId) {
        String sessionKey = SESSION_KEY_PREFIX + chatSessionId;
        Object session = redisTemplate.opsForValue().get(sessionKey);
        convertToRedisSession(session).ifPresent(redis -> {
            redis.setLastActivityAt(LocalDateTime.now());
            redisTemplate.opsForValue().set(sessionKey, redis, SESSION_TTL);
        });
    }

    @Override
    public void updateSessionStatus(Long chatSessionId, ChatStatus status) {
        String sessionKey = SESSION_KEY_PREFIX + chatSessionId;
        Object session = redisTemplate.opsForValue().get(sessionKey);
        convertToRedisSession(session).ifPresent(redis -> {
            redis.setStatus(status);
            redis.setLastActivityAt(LocalDateTime.now());
            redisTemplate.opsForValue().set(sessionKey, redis, SESSION_TTL);
        });
    }

    @Override
    public void assignAgent(Long chatSessionId, Long agentId, String agentName) {
        String sessionKey = SESSION_KEY_PREFIX + chatSessionId;
        Object session = redisTemplate.opsForValue().get(sessionKey);
        convertToRedisSession(session).ifPresent(redis -> {
            redis.setAssignedAgentId(agentId);
            redis.setAssignedAgentName(agentName);
            redis.setStatus(ChatStatus.ACTIVE);
            redis.setLastActivityAt(LocalDateTime.now());
            redisTemplate.opsForValue().set(sessionKey, redis, SESSION_TTL);
        });
    }

    @Override
    public void setCustomerTyping(Long chatSessionId, boolean isTyping) {
        String sessionKey = SESSION_KEY_PREFIX + chatSessionId;
        Object session = redisTemplate.opsForValue().get(sessionKey);
        convertToRedisSession(session).ifPresent(redis -> {
            redis.setCustomerTyping(isTyping);
            redisTemplate.opsForValue().set(sessionKey, redis, SESSION_TTL);
        });
    }

    @Override
    public void setAgentTyping(Long chatSessionId, boolean isTyping) {
        String sessionKey = SESSION_KEY_PREFIX + chatSessionId;
        Object session = redisTemplate.opsForValue().get(sessionKey);
        convertToRedisSession(session).ifPresent(redis -> {
            redis.setAgentTyping(isTyping);
            redisTemplate.opsForValue().set(sessionKey, redis, SESSION_TTL);
        });
    }

    @Override
    public void setCustomerTypingPreview(Long chatSessionId, String text) {
        String sessionKey = SESSION_KEY_PREFIX + chatSessionId;
        Object session = redisTemplate.opsForValue().get(sessionKey);
        convertToRedisSession(session).ifPresent(redis -> {
            redis.setCustomerTyping(text != null && !text.isEmpty());
            redis.setCustomerTypingPreview(text);
            redisTemplate.opsForValue().set(sessionKey, redis, SESSION_TTL);
        });
    }

    @Override
    public String getCustomerTypingPreview(Long chatSessionId) {
        String sessionKey = SESSION_KEY_PREFIX + chatSessionId;
        Object session = redisTemplate.opsForValue().get(sessionKey);
        return convertToRedisSession(session)
                .map(RedisActiveChatSession::getCustomerTypingPreview)
                .orElse(null);
    }

    @Override
    public void closeSession(Long chatSessionId) {
        String sessionKey = SESSION_KEY_PREFIX + chatSessionId;
        Object session = redisTemplate.opsForValue().get(sessionKey);
        convertToRedisSession(session).ifPresent(redis -> {
            String orgKey = ORG_SESSIONS_KEY_PREFIX + redis.getOrganizationId();
            String customerKey = CUSTOMER_SESSION_KEY_PREFIX + redis.getCustomerSessionId();

            redisTemplate.delete(sessionKey);
            redisTemplate.opsForSet().remove(orgKey, chatSessionId.toString());
            redisTemplate.delete(customerKey);
            redisTemplate.opsForSet().remove(ACTIVE_SESSIONS_KEY, chatSessionId.toString());
        });
    }

    private ActiveChatSession mapToActiveChatSession(RedisActiveChatSession redis) {
        return new ActiveChatSession(
                redis.getChatSessionId(),
                redis.getOrganizationId(),
                redis.getCustomerId(),
                redis.getCustomerSessionId(),
                redis.getCustomerDisplayName(),
                redis.getAssignedAgentId(),
                redis.getAssignedAgentName(),
                redis.getStatus(),
                redis.getPageUrl(),
                redis.getUnreadCount(),
                redis.isCustomerTyping(),
                redis.isAgentTyping(),
                redis.getCustomerTypingPreview()
        );
    }
}
