package pl.lingrochat.infra.redis.service;

import tools.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.stereotype.Service;
import pl.lingrochat.core.port.ChatEventPublisher;
import pl.lingrochat.infra.redis.model.RedisChatMessage;

import jakarta.annotation.PostConstruct;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Implementacja ChatEventPublisher używająca Redis Pub/Sub
 */
@Service
@Slf4j
public class RedisPubSubService implements ChatEventPublisher {

    private final StringRedisTemplate stringRedisTemplate;
    private final RedisMessageListenerContainer listenerContainer;
    private final ObjectMapper redisObjectMapper;

    private static final String CHAT_CHANNEL_PREFIX = "channel:chat:";
    private static final String ORG_CHANNEL_PREFIX = "channel:org:";
    private static final String GLOBAL_CHANNEL = "channel:global";

    private final Map<String, MessageListener> activeListeners = new ConcurrentHashMap<>();

    public RedisPubSubService(StringRedisTemplate stringRedisTemplate,
                               RedisMessageListenerContainer listenerContainer,
                               ObjectMapper redisObjectMapper) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.listenerContainer = listenerContainer;
        this.redisObjectMapper = redisObjectMapper;
    }

    @PostConstruct
    public void init() {
        log.info("Inicjalizacja Redis Pub/Sub Service");
    }

    @Override
    public void publishToChatChannel(Long chatSessionId, ChatMessage message) {
        String channel = CHAT_CHANNEL_PREFIX + chatSessionId;
        RedisChatMessage redisMessage = mapToRedisMessage(message);
        publish(channel, redisMessage);
    }

    @Override
    public void publishToOrganizationChannel(Long organizationId, ChatMessage message) {
        String channel = ORG_CHANNEL_PREFIX + organizationId;
        RedisChatMessage redisMessage = mapToRedisMessage(message);
        publish(channel, redisMessage);
    }

    @Override
    public void publishToGlobalChannel(ChatMessage message) {
        RedisChatMessage redisMessage = mapToRedisMessage(message);
        publish(GLOBAL_CHANNEL, redisMessage);
    }

    private void publish(String channel, RedisChatMessage message) {
        try {
            String messageJson = redisObjectMapper.writeValueAsString(message);
            stringRedisTemplate.convertAndSend(channel, messageJson);
            log.debug("Opublikowano wiadomość do kanału {}: {}", channel, message.getMessageId());
        } catch (Exception e) {
            log.error("Błąd publikowania wiadomości: {}", e.getMessage());
        }
    }

    public void subscribeToChatChannel(Long chatSessionId, Consumer<RedisChatMessage> handler) {
        String channel = CHAT_CHANNEL_PREFIX + chatSessionId;
        subscribe(channel, handler);
    }

    public void subscribeToOrganizationChannel(Long organizationId, Consumer<RedisChatMessage> handler) {
        String channel = ORG_CHANNEL_PREFIX + organizationId;
        subscribe(channel, handler);
    }

    public void unsubscribeFromChatChannel(Long chatSessionId) {
        String channel = CHAT_CHANNEL_PREFIX + chatSessionId;
        unsubscribe(channel);
    }

    public void unsubscribeFromOrganizationChannel(Long organizationId) {
        String channel = ORG_CHANNEL_PREFIX + organizationId;
        unsubscribe(channel);
    }

    private void subscribe(String channel, Consumer<RedisChatMessage> handler) {
        if (activeListeners.containsKey(channel)) {
            return;
        }

        MessageListener listener = (message, pattern) -> {
            try {
                String json = new String(message.getBody());
                RedisChatMessage chatMessage = redisObjectMapper.readValue(json, RedisChatMessage.class);
                handler.accept(chatMessage);
            } catch (Exception e) {
                log.error("Błąd przetwarzania wiadomości: {}", e.getMessage());
            }
        };

        listenerContainer.addMessageListener(listener, new ChannelTopic(channel));
        activeListeners.put(channel, listener);
        log.info("Subskrybowano kanał: {}", channel);
    }

    private void unsubscribe(String channel) {
        MessageListener listener = activeListeners.remove(channel);
        if (listener != null) {
            listenerContainer.removeMessageListener(listener);
            log.info("Anulowano subskrypcję kanału: {}", channel);
        }
    }

    private RedisChatMessage mapToRedisMessage(ChatMessage message) {
        return RedisChatMessage.builder()
                .messageId(message.messageId())
                .chatSessionId(message.chatSessionId())
                .organizationId(message.organizationId())
                .senderType(message.senderType())
                .senderId(message.senderId())
                .senderName(message.senderName())
                .content(message.content())
                .messageType(message.messageType())
                .timestamp(message.timestamp())
                .action(message.action())
                .persisted(message.persisted())
                .build();
    }
}
