package pl.lingrochat.api.controller.rest;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import pl.lingrochat.api.dto.request.SendMessageRequest;
import pl.lingrochat.api.dto.response.ChatAccessResponse;
import pl.lingrochat.api.dto.response.ChatSessionResponse;
import pl.lingrochat.api.dto.response.MessageResponse;
import pl.lingrochat.core.entity.ChatSession;
import pl.lingrochat.core.entity.Message;
import pl.lingrochat.core.service.ChatService;
import pl.lingrochat.security.principal.UserPrincipal;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/chats")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @GetMapping
    public ResponseEntity<List<ChatSessionResponse>> getChats(
            @AuthenticationPrincipal UserPrincipal principal) {

        List<ChatSessionResponse> chats = chatService.getChatSessionsForOrganization(principal.getOrganizationId())
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(chats);
    }

    @GetMapping("/{chatSessionId}/messages")
    public ResponseEntity<List<MessageResponse>> getMessages(
            @PathVariable Long chatSessionId) {

        List<Message> messages = chatService.getMessagesForSession(chatSessionId);
        ChatSession session = chatService.getChatSession(chatSessionId);

        List<MessageResponse> responses = messages.stream()
                .map(m -> mapMessageToResponse(m, chatService.getSenderName(m, session)))
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @PostMapping("/{chatSessionId}/messages")
    public ResponseEntity<MessageResponse> sendMessage(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long chatSessionId,
            @Valid @RequestBody SendMessageRequest request) {

        Message message = chatService.sendAgentMessage(
                chatSessionId, principal.getId(), request.getContent(), request.getMessageType());

        return ResponseEntity.ok(mapMessageToResponse(message, principal.getFullName()));
    }

    @PostMapping("/{chatSessionId}/assign")
    public ResponseEntity<ChatSessionResponse> assignToChat(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long chatSessionId) {

        ChatSession session = chatService.assignAgent(chatSessionId, principal.getId());
        return ResponseEntity.ok(mapToResponse(session));
    }

    @PostMapping("/{chatSessionId}/close")
    public ResponseEntity<Void> closeChat(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long chatSessionId) {

        chatService.closeChatSession(chatSessionId, principal.getId());
        return ResponseEntity.ok().build();
    }

    /**
     * Pobiera informacje o dostępie agenta do czatu.
     * Określa czy agent może pisać czy tylko oglądać.
     */
    @GetMapping("/{chatSessionId}/access")
    public ResponseEntity<ChatAccessResponse> getChatAccess(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long chatSessionId) {

        var accessInfo = chatService.getChatAccessInfo(chatSessionId, principal.getId());

        return ResponseEntity.ok(ChatAccessResponse.builder()
                .chatSessionId(accessInfo.chatSessionId())
                .canWrite(accessInfo.canWrite())
                .isReadOnly(!accessInfo.canWrite())
                .assignedAgentId(accessInfo.assignedAgentId())
                .assignedAgentName(accessInfo.assignedAgentName())
                .status(accessInfo.status().name())
                .build());
    }

    private ChatSessionResponse mapToResponse(ChatSession session) {
        List<Message> messages = chatService.getMessagesForSession(session.getId());
        Message lastMessage = messages.isEmpty() ? null : messages.get(messages.size() - 1);

        return ChatSessionResponse.builder()
                .id(session.getId())
                .status(session.getStatus())
                .startedAt(session.getStartedAt())
                .endedAt(session.getEndedAt())
                .customer(ChatSessionResponse.CustomerInfo.builder()
                        .id(session.getCustomer().getId())
                        .displayName(session.getCustomer().getDisplayName())
                        .pageUrl(session.getCustomer().getPageUrl())
                        .build())
                .assignedAgent(session.getAssignedAgent() != null ?
                        ChatSessionResponse.AgentInfo.builder()
                                .id(session.getAssignedAgent().getId())
                                .fullName(session.getAssignedAgent().getFullName())
                                .avatarUrl(session.getAssignedAgent().getAvatarUrl())
                                .build() : null)
                .lastMessage(lastMessage != null ?
                        mapMessageToResponse(lastMessage, chatService.getSenderName(lastMessage, session)) : null)
                .unreadCount(chatService.countUnreadMessages(session.getId()))
                .build();
    }

    private MessageResponse mapMessageToResponse(Message message, String senderName) {
        return MessageResponse.builder()
                .id(message.getId())
                .chatSessionId(message.getChatSession().getId())
                .senderType(message.getSenderType())
                .senderId(message.getSenderId())
                .senderName(senderName)
                .content(message.getContent())
                .messageType(message.getMessageType())
                .createdAt(message.getCreatedAt())
                .readAt(message.getReadAt())
                .build();
    }
}
