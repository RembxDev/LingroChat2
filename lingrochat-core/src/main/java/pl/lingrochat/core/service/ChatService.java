package pl.lingrochat.core.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.lingrochat.core.entity.ChatSession;
import pl.lingrochat.core.entity.Customer;
import pl.lingrochat.core.entity.Message;
import pl.lingrochat.core.entity.User;
import pl.lingrochat.core.entity.enums.ChatStatus;
import pl.lingrochat.core.entity.enums.MessageType;
import pl.lingrochat.core.entity.enums.SenderType;
import pl.lingrochat.core.exception.ChatLockedException;
import pl.lingrochat.core.exception.ResourceNotFoundException;
import pl.lingrochat.core.port.*;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChatService {

    private final ChatSessionRepository chatSessionRepository;
    private final MessageRepository messageRepository;
    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final WebSocketMessageSender webSocketMessageSender;
    private final ChatSessionCache chatSessionCache;
    private final DistributedLockStore lockStore;
    private final ChatQueueStore chatQueueStore;

    @Transactional
    public ChatSession startChatSession(String customerSessionId, String firstMessageContent) {
        Customer customer = customerRepository.findBySessionId(customerSessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Klient o sessionId " + customerSessionId + " nie istnieje"));

        chatSessionRepository.findByCustomerIdAndStatus(customer.getId(), ChatStatus.ACTIVE)
                .ifPresent(session -> {
                    throw new IllegalArgumentException("Klient ma juz aktywna sesje czatu");
                });

        chatSessionRepository.findByCustomerIdAndStatus(customer.getId(), ChatStatus.PENDING)
                .ifPresent(session -> {
                    throw new IllegalArgumentException("Klient ma juz oczekujaca sesje czatu");
                });

        ChatSession session = ChatSession.builder()
                .organization(customer.getOrganization())
                .customer(customer)
                .status(ChatStatus.PENDING)
                .build();

        session = chatSessionRepository.save(session);

        if (firstMessageContent != null && !firstMessageContent.isBlank()) {
            Message message = Message.builder()
                    .chatSession(session)
                    .senderType(SenderType.CUSTOMER)
                    .senderId(customer.getId())
                    .content(firstMessageContent)
                    .messageType(MessageType.TEXT)
                    .build();
            messageRepository.save(message);
        }


        chatQueueStore.addToWaitingQueue(
                session.getOrganization().getId(),
                session.getId(),
                customer.getDisplayName(),
                firstMessageContent,
                customer.getPageUrl()
        );


        chatSessionCache.registerActiveSession(session);

        webSocketMessageSender.notifyNewChat(session, firstMessageContent);

        return session;
    }

    @Transactional
    public Message sendCustomerMessage(Long chatSessionId, String customerSessionId, String content, String messageType) {
        ChatSession session = chatSessionRepository.findByIdWithDetails(chatSessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Sesja czatu", chatSessionId));

        Customer customer = customerRepository.findBySessionId(customerSessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Klient nie znaleziony"));

        if (!session.getCustomer().getId().equals(customer.getId())) {
            throw new IllegalArgumentException("Brak dostepu do tej sesji czatu");
        }

        Message message = Message.builder()
                .chatSession(session)
                .senderType(SenderType.CUSTOMER)
                .senderId(customer.getId())
                .content(content)
                .messageType(parseMessageType(messageType))
                .build();

        message = messageRepository.save(message);

        WebSocketMessageSender.MessagePayload payload = new WebSocketMessageSender.MessagePayload(
                message.getId(),
                chatSessionId,
                message.getSenderType(),
                message.getSenderId(),
                customer.getDisplayName(),
                message.getContent(),
                message.getMessageType(),
                message.getCreatedAt(),
                message.getReadAt()
        );
        webSocketMessageSender.sendMessageToChat(chatSessionId, payload);

        return message;
    }

    @Transactional
    public Message sendAgentMessage(Long chatSessionId, Long agentId, String content, String messageType) {
        ChatSession session = chatSessionRepository.findByIdWithDetails(chatSessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Sesja czatu", chatSessionId));

        User agent = userRepository.findById(agentId)
                .orElseThrow(() -> new ResourceNotFoundException("Agent", agentId));

        if (!session.getOrganization().getId().equals(agent.getOrganization().getId())) {
            throw new IllegalArgumentException("Brak dostepu do tej sesji czatu");
        }


        if (session.getAssignedAgent() != null && !session.getAssignedAgent().getId().equals(agentId)) {
            throw new ChatLockedException(chatSessionId, session.getAssignedAgent().getFullName());
        }

        boolean agentJustJoined = false;
        if (session.getStatus() == ChatStatus.PENDING) {
            session.setAssignedAgent(agent);
            session.setStatus(ChatStatus.ACTIVE);
            session.setFirstResponseAt(LocalDateTime.now());
            chatSessionRepository.save(session);
            agentJustJoined = true;
        } else if (session.getFirstResponseAt() == null) {
            session.setFirstResponseAt(LocalDateTime.now());
            chatSessionRepository.save(session);
        }

        if (agentJustJoined) {
            webSocketMessageSender.notifyAgentJoined(chatSessionId, agent.getFullName());
        }

        Message message = Message.builder()
                .chatSession(session)
                .senderType(SenderType.AGENT)
                .senderId(agentId)
                .content(content)
                .messageType(parseMessageType(messageType))
                .build();

        message = messageRepository.save(message);

        WebSocketMessageSender.MessagePayload payload = new WebSocketMessageSender.MessagePayload(
                message.getId(),
                chatSessionId,
                message.getSenderType(),
                message.getSenderId(),
                agent.getFullName(),
                message.getContent(),
                message.getMessageType(),
                message.getCreatedAt(),
                message.getReadAt()
        );
        webSocketMessageSender.sendMessageToChat(chatSessionId, payload);

        return message;
    }

    public List<ChatSession> getChatSessionsForOrganization(Long organizationId) {
        return chatSessionRepository.findActiveSessionsByOrganization(organizationId);
    }

    public List<Message> getMessagesForSession(Long chatSessionId) {
        chatSessionRepository.findByIdWithDetails(chatSessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Sesja czatu", chatSessionId));
        return messageRepository.findByChatSessionIdOrderByCreatedAtAsc(chatSessionId);
    }

    public ChatSession getChatSession(Long chatSessionId) {
        return chatSessionRepository.findByIdWithDetails(chatSessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Sesja czatu", chatSessionId));
    }

    @Transactional
    public void closeChatSession(Long chatSessionId, Long agentId) {
        ChatSession session = chatSessionRepository.findByIdWithDetails(chatSessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Sesja czatu", chatSessionId));

        // Sprawdź czy agent jest przypisany do tego czatu
        if (session.getAssignedAgent() == null) {
            throw new ChatLockedException(chatSessionId, "Czat nie jest przypisany do żadnego agenta");
        }

        if (!session.getAssignedAgent().getId().equals(agentId)) {
            throw new ChatLockedException(chatSessionId, session.getAssignedAgent().getFullName());
        }

        session.setStatus(ChatStatus.CLOSED);
        session.setEndedAt(LocalDateTime.now());
        chatSessionRepository.save(session);

        Message systemMessage = Message.builder()
                .chatSession(session)
                .senderType(SenderType.SYSTEM)
                .content("Czat zostal zakonczony")
                .messageType(MessageType.SYSTEM)
                .build();
        messageRepository.save(systemMessage);

        webSocketMessageSender.notifyChatClosed(chatSessionId, session.getOrganization().getId());
    }

    @Transactional
    public ChatSession assignAgent(Long chatSessionId, Long agentId) {

        if (!lockStore.tryLockChat(chatSessionId, agentId)) {

            lockStore.getLockHolder(chatSessionId)
                    .ifPresent(holderId -> {
                        if (!holderId.equals(agentId)) {
                            throw new ChatLockedException(chatSessionId, "Inny agent");
                        }
                    });
        }

        try {
            ChatSession session = chatSessionRepository.findByIdWithDetails(chatSessionId)
                    .orElseThrow(() -> new ResourceNotFoundException("Sesja czatu", chatSessionId));


            if (session.getAssignedAgent() != null && !session.getAssignedAgent().getId().equals(agentId)) {
                throw new ChatLockedException(chatSessionId, session.getAssignedAgent().getFullName());
            }

            User agent = userRepository.findById(agentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Agent", agentId));

            session.setAssignedAgent(agent);
            if (session.getStatus() == ChatStatus.PENDING) {
                session.setStatus(ChatStatus.ACTIVE);

                chatQueueStore.removeFromWaitingQueue(session.getOrganization().getId(), chatSessionId);
            }

            session = chatSessionRepository.save(session);


            chatSessionCache.assignAgent(chatSessionId, agentId, agent.getFullName());

            webSocketMessageSender.notifyAgentJoined(chatSessionId, agent.getFullName());

            return session;
        } finally {

            lockStore.unlockChat(chatSessionId, agentId);
        }
    }

    @Transactional
    public void rateChatSession(Long chatSessionId, String customerSessionId, Integer rating, String comment) {
        ChatSession session = chatSessionRepository.findById(chatSessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Sesja czatu", chatSessionId));

        Customer customer = customerRepository.findBySessionId(customerSessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Klient nie znaleziony"));

        if (!session.getCustomer().getId().equals(customer.getId())) {
            throw new IllegalArgumentException("Brak dostępu do tej sesji czatu");
        }

        if (session.getStatus() != ChatStatus.CLOSED) {
            throw new IllegalArgumentException("Można oceniać tylko zakończone czaty");
        }

        session.setRating(rating);
        session.setRatingComment(comment);
        chatSessionRepository.save(session);
    }

    public String getSenderName(Message message, ChatSession session) {
        return switch (message.getSenderType()) {
            case CUSTOMER -> session.getCustomer().getDisplayName();
            case AGENT -> {
                if (message.getSenderId() != null) {
                    yield userRepository.findById(message.getSenderId())
                            .map(User::getFullName)
                            .orElse("Agent");
                }
                yield "Agent";
            }
            case SYSTEM -> "System";
        };
    }

    public long countUnreadMessages(Long chatSessionId) {
        return messageRepository.countUnreadMessages(chatSessionId);
    }

    /**
     * Sprawdza czy agent może pisać w danym czacie.
     * Agent może pisać tylko jeśli:
     * - Czat nie ma przypisanego agenta (status PENDING)
     * - Agent jest przypisany do tego czatu
     */
    public boolean canAgentWrite(Long chatSessionId, Long agentId) {
        return chatSessionRepository.findByIdWithDetails(chatSessionId)
                .map(session -> {
                    if (session.getAssignedAgent() == null) {
                        return true; // Nikt nie jest przypisany, każdy może podjąć
                    }
                    return session.getAssignedAgent().getId().equals(agentId);
                })
                .orElse(false);
    }

    /**
     * Pobiera informacje o czacie z uwzględnieniem uprawnień agenta
     */
    public ChatAccessInfo getChatAccessInfo(Long chatSessionId, Long agentId) {
        ChatSession session = chatSessionRepository.findByIdWithDetails(chatSessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Sesja czatu", chatSessionId));

        boolean canWrite = session.getAssignedAgent() == null ||
                           session.getAssignedAgent().getId().equals(agentId);

        String assignedAgentName = session.getAssignedAgent() != null
                ? session.getAssignedAgent().getFullName()
                : null;

        Long assignedAgentId = session.getAssignedAgent() != null
                ? session.getAssignedAgent().getId()
                : null;

        return new ChatAccessInfo(
                chatSessionId,
                canWrite,
                assignedAgentId,
                assignedAgentName,
                session.getStatus()
        );
    }

    /**
     * Rekord zawierający informacje o dostępie do czatu
     */
    public record ChatAccessInfo(
            Long chatSessionId,
            boolean canWrite,
            Long assignedAgentId,
            String assignedAgentName,
            ChatStatus status
    ) {}

    private MessageType parseMessageType(String type) {
        if (type == null) return MessageType.TEXT;
        try {
            return MessageType.valueOf(type.toUpperCase());
        } catch (IllegalArgumentException e) {
            return MessageType.TEXT;
        }
    }
}
