package pl.lingrochat.tests.unit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.lingrochat.core.entity.ChatSession;
import pl.lingrochat.core.entity.Customer;
import pl.lingrochat.core.entity.Message;
import pl.lingrochat.core.entity.Organization;
import pl.lingrochat.core.entity.User;
import pl.lingrochat.core.entity.enums.ChatStatus;
import pl.lingrochat.core.entity.enums.SenderType;
import pl.lingrochat.core.exception.ChatLockedException;
import pl.lingrochat.core.port.*;
import pl.lingrochat.core.service.ChatService;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Test jednostkowy logiki domenowej {@link ChatService}.
 *
 * <p>Pokrywa kryteria z tabeli:
 * <em>"Sprawdzenie tworzenia sesji, przypisywania agenta i zapisu wiadomości."</em></p>
 *
 * Brak Springa, brak bazy - czyste mocki.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("ChatService - jednostkowe testy logiki domenowej")
class ChatServiceUnitTest {

    @Mock private ChatSessionRepository chatSessionRepository;
    @Mock private MessageRepository messageRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private UserRepository userRepository;
    @Mock private WebSocketMessageSender webSocketMessageSender;
    @Mock private ChatSessionCache chatSessionCache;
    @Mock private DistributedLockStore lockStore;
    @Mock private ChatQueueStore chatQueueStore;

    @InjectMocks private ChatService chatService;

    private Organization org;
    private Customer customer;
    private User agent;

    @BeforeEach
    void setUp() {
        org = Organization.builder().name("Org").build();
        org.setId(10L);

        customer = Customer.builder()
                .organization(org)
                .sessionId("cust-session")
                .pageUrl("https://shop.example/cart")
                .build();
        customer.setId(100L);

        agent = User.builder()
                .organization(org)
                .email("agent@org.test")
                .firstName("Anna")
                .lastName("Agent")
                .build();
        agent.setId(200L);
    }

    @Test
    @DisplayName("startChatSession tworzy sesję PENDING, zapisuje 1. wiadomość i publikuje NEW_CHAT")
    void startChatSession_createsPendingSessionAndPublishesNewChat() {
        when(customerRepository.findBySessionId("cust-session")).thenReturn(Optional.of(customer));
        when(chatSessionRepository.findByCustomerIdAndStatus(100L, ChatStatus.ACTIVE)).thenReturn(Optional.empty());
        when(chatSessionRepository.findByCustomerIdAndStatus(100L, ChatStatus.PENDING)).thenReturn(Optional.empty());
        when(chatSessionRepository.save(any(ChatSession.class))).thenAnswer(inv -> {
            ChatSession s = inv.getArgument(0);
            s.setId(999L);
            return s;
        });

        ChatSession result = chatService.startChatSession("cust-session", "Cześć, mam problem");

        assertThat(result.getStatus()).isEqualTo(ChatStatus.PENDING);
        assertThat(result.getCustomer()).isEqualTo(customer);
        assertThat(result.getOrganization()).isEqualTo(org);

        // Wiadomość zapisana raz - od klienta, typ TEXT
        ArgumentCaptor<Message> msgCaptor = ArgumentCaptor.forClass(Message.class);
        verify(messageRepository, times(1)).save(msgCaptor.capture());
        assertThat(msgCaptor.getValue().getSenderType()).isEqualTo(SenderType.CUSTOMER);
        assertThat(msgCaptor.getValue().getContent()).isEqualTo("Cześć, mam problem");

        // Powiadomienia + cache + kolejka
        verify(chatQueueStore).addToWaitingQueue(eq(10L), eq(999L), any(), eq("Cześć, mam problem"), any());
        verify(chatSessionCache).registerActiveSession(any(ChatSession.class));
        verify(webSocketMessageSender).notifyNewChat(any(ChatSession.class), eq("Cześć, mam problem"));
    }

    @Test
    @DisplayName("startChatSession bez treści wiadomości NIE zapisuje Message")
    void startChatSession_withoutContent_doesNotSaveMessage() {
        when(customerRepository.findBySessionId("cust-session")).thenReturn(Optional.of(customer));
        when(chatSessionRepository.findByCustomerIdAndStatus(any(), any())).thenReturn(Optional.empty());
        when(chatSessionRepository.save(any(ChatSession.class))).thenAnswer(inv -> {
            ChatSession s = inv.getArgument(0);
            s.setId(1L);
            return s;
        });

        chatService.startChatSession("cust-session", "  "); // blank

        verify(messageRepository, never()).save(any());
    }

    @Test
    @DisplayName("startChatSession rzuca, gdy klient ma już aktywny czat")
    void startChatSession_rejectsWhenCustomerHasActiveSession() {
        when(customerRepository.findBySessionId("cust-session")).thenReturn(Optional.of(customer));
        when(chatSessionRepository.findByCustomerIdAndStatus(100L, ChatStatus.ACTIVE))
                .thenReturn(Optional.of(new ChatSession()));

        assertThatThrownBy(() -> chatService.startChatSession("cust-session", "hej"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("aktywna");

        verify(chatSessionRepository, never()).save(any());
    }

    @Test
    @DisplayName("sendAgentMessage przypisuje agenta, ustawia ACTIVE i emituje AGENT_JOINED")
    void sendAgentMessage_assignsAgentAndEmitsAgentJoined() {
        ChatSession pending = ChatSession.builder()
                .organization(org)
                .customer(customer)
                .status(ChatStatus.PENDING)
                .build();
        pending.setId(500L);

        when(chatSessionRepository.findByIdWithDetails(500L)).thenReturn(Optional.of(pending));
        when(userRepository.findById(200L)).thenReturn(Optional.of(agent));
        when(chatSessionRepository.save(any(ChatSession.class))).thenAnswer(inv -> inv.getArgument(0));
        when(messageRepository.save(any(Message.class))).thenAnswer(inv -> {
            Message m = inv.getArgument(0);
            m.setId(7777L);
            return m;
        });

        Message msg = chatService.sendAgentMessage(500L, 200L, "Witam", "TEXT");

        // Stan sesji
        assertThat(pending.getStatus()).isEqualTo(ChatStatus.ACTIVE);
        assertThat(pending.getAssignedAgent()).isEqualTo(agent);
        assertThat(pending.getFirstResponseAt()).isNotNull();

        // Wiadomość
        assertThat(msg.getSenderType()).isEqualTo(SenderType.AGENT);
        assertThat(msg.getSenderId()).isEqualTo(200L);
        assertThat(msg.getContent()).isEqualTo("Witam");

        // Eventy: AGENT_JOINED + NEW_MESSAGE
        verify(webSocketMessageSender).notifyAgentJoined(500L, agent.getFullName());
        verify(webSocketMessageSender).sendMessageToChat(eq(500L), any(WebSocketMessageSender.MessagePayload.class));
    }

    @Test
    @DisplayName("sendAgentMessage rzuca ChatLockedException, gdy inny agent jest przypisany")
    void sendAgentMessage_rejectsWhenChatIsLockedByAnotherAgent() {
        User otherAgent = User.builder().organization(org).firstName("Inny").lastName("Agent").build();
        otherAgent.setId(999L);

        ChatSession active = ChatSession.builder()
                .organization(org)
                .customer(customer)
                .assignedAgent(otherAgent)
                .status(ChatStatus.ACTIVE)
                .build();
        active.setId(500L);

        when(chatSessionRepository.findByIdWithDetails(500L)).thenReturn(Optional.of(active));
        when(userRepository.findById(200L)).thenReturn(Optional.of(agent));

        assertThatThrownBy(() -> chatService.sendAgentMessage(500L, 200L, "Cześć", "TEXT"))
                .isInstanceOf(ChatLockedException.class);

        verify(messageRepository, never()).save(any());
    }
}

