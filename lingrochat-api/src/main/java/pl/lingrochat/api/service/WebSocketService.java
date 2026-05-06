package pl.lingrochat.api.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import pl.lingrochat.api.websocket.ChatMessageDTO;
import pl.lingrochat.api.websocket.ChatNotificationDTO;
import pl.lingrochat.core.entity.ChatSession;
import pl.lingrochat.core.entity.enums.MessageType;
import pl.lingrochat.core.port.ChatEventPublisher;
import pl.lingrochat.core.port.ChatSessionCache;
import pl.lingrochat.core.port.WebSocketMessageSender;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class WebSocketService implements WebSocketMessageSender {

    private final SimpMessagingTemplate messagingTemplate;
    private final ChatSessionCache chatSessionCache;
    private final ChatEventPublisher chatEventPublisher;

    @Override
    public void sendMessageToChat(Long chatSessionId, MessagePayload message) {
        String destination = "/topic/chat." + chatSessionId;

        ChatMessageDTO dto = ChatMessageDTO.builder()
                .id(message.id())
                .chatSessionId(message.chatSessionId())
                .senderType(message.senderType())
                .senderId(message.senderId())
                .senderName(message.senderName())
                .content(message.content())
                .messageType(message.messageType())
                .createdAt(message.createdAt())
                .action("NEW_MESSAGE")
                .build();

        log.debug("Wysylanie wiadomosci do {}: {}", destination, dto);
        messagingTemplate.convertAndSend(destination, dto);

        chatSessionCache.updateLastActivity(chatSessionId);
    }

    @Override
    public void notifyNewChat(ChatSession session, String firstMessageContent) {
        String destination = "/topic/organization." + session.getOrganization().getId() + ".chats";

        ChatNotificationDTO notification = ChatNotificationDTO.builder()
                .chatSessionId(session.getId())
                .organizationId(session.getOrganization().getId())
                .customerDisplayName(session.getCustomer().getDisplayName())
                .pageUrl(session.getCustomer().getPageUrl())
                .firstMessage(firstMessageContent)
                .action("NEW_CHAT")
                .build();

        log.debug("Powiadomienie o nowym czacie do {}: {}", destination, notification);
        messagingTemplate.convertAndSend(destination, notification);

        // Zarejestruj sesję w cache
        chatSessionCache.registerActiveSession(session);
    }

    @Override
    public void notifyAgentJoined(Long chatSessionId, String agentName) {
        String destination = "/topic/chat." + chatSessionId;

        ChatMessageDTO notification = ChatMessageDTO.builder()
                .chatSessionId(chatSessionId)
                .senderName(agentName)
                .content(agentName + " dołączył do czatu")
                .messageType(MessageType.SYSTEM)
                .createdAt(LocalDateTime.now())
                .action("AGENT_JOINED")
                .build();

        messagingTemplate.convertAndSend(destination, notification);
    }

    @Override
    public void notifyChatClosed(Long chatSessionId, Long organizationId) {
        String chatDestination = "/topic/chat." + chatSessionId;
        ChatMessageDTO closedMessage = ChatMessageDTO.builder()
                .chatSessionId(chatSessionId)
                .content("Czat został zakończony")
                .messageType(MessageType.SYSTEM)
                .createdAt(LocalDateTime.now())
                .action("CHAT_CLOSED")
                .build();
        messagingTemplate.convertAndSend(chatDestination, closedMessage);

        String orgDestination = "/topic/organization." + organizationId + ".chats";
        ChatNotificationDTO notification = ChatNotificationDTO.builder()
                .chatSessionId(chatSessionId)
                .organizationId(organizationId)
                .action("CHAT_CLOSED")
                .build();
        messagingTemplate.convertAndSend(orgDestination, notification);

        chatSessionCache.closeSession(chatSessionId);
    }

    @Override
    public void sendTypingIndicator(Long chatSessionId, String senderName, boolean isTyping) {
        String destination = "/topic/chat." + chatSessionId;

        ChatMessageDTO typing = ChatMessageDTO.builder()
                .chatSessionId(chatSessionId)
                .senderName(senderName)
                .action(isTyping ? "TYPING" : "STOPPED_TYPING")
                .createdAt(LocalDateTime.now())
                .build();

        messagingTemplate.convertAndSend(destination, typing);
    }
}
