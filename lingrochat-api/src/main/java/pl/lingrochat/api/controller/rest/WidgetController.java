package pl.lingrochat.api.controller.rest;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pl.lingrochat.api.dto.request.RateChatRequest;
import pl.lingrochat.api.dto.request.SendMessageRequest;
import pl.lingrochat.api.dto.request.WidgetInitRequest;
import pl.lingrochat.api.dto.response.*;
import pl.lingrochat.core.entity.ChatSession;
import pl.lingrochat.core.entity.Message;
import pl.lingrochat.core.service.ChatService;
import pl.lingrochat.core.service.WidgetService;
import pl.lingrochat.infra.redis.service.RedisRateLimitService;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/widget")
@RequiredArgsConstructor
@Slf4j
public class WidgetController {

    private final WidgetService widgetService;
    private final ChatService chatService;
    private final RedisRateLimitService rateLimitService;

    @PostMapping("/init")
    public ResponseEntity<?> initWidget(
            @RequestHeader("X-API-Key") String apiKey,
            @RequestHeader(value = "X-Customer-Session", required = false) String customerSession,
            @RequestHeader(value = "Origin", required = false) String origin,
            @RequestHeader(value = "Referer", required = false) String referer,
            @RequestBody(required = false) WidgetInitRequest request,
            HttpServletRequest httpRequest) {

        String ipAddress = getClientIpAddress(httpRequest);

        // Rate limiting - max 20 init requests per minute per IP
        if (!rateLimitService.allowWidgetInit(ipAddress)) {
            log.warn("Rate limit exceeded for widget init from IP: {}", ipAddress);
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(new ErrorResponse(429, "Zbyt wiele żądań. Spróbuj ponownie za chwilę."));
        }

        // Użyj Origin lub Referer do walidacji domeny
        String requestOrigin = origin != null ? origin : referer;

        log.info("Widget init request - API Key: {}, Session: {}, Origin: {}",
                apiKey != null ? apiKey.substring(0, Math.min(10, apiKey.length())) + "..." : "null",
                customerSession, requestOrigin);

        WidgetService.WidgetInitResult result = widgetService.initializeWidgetWithOrigin(
                apiKey,
                customerSession,
                request != null ? request.getPageUrl() : null,
                request != null ? request.getUserAgent() : null,
                ipAddress,
                requestOrigin
        );

        log.info("Widget init success - customerSessionId: {}", result.customerSessionId());

        return ResponseEntity.ok(WidgetInitResponse.builder()
                .customerSessionId(result.customerSessionId())
                .chatSessionId(result.chatSessionId())
                .config(WidgetConfigResponse.builder()
                        .organizationName(result.organizationName())
                        .widgetColor(result.widgetColor())
                        .welcomeMessage(result.welcomeMessage())
                        .agentsAvailable(result.agentsAvailable())
                        .build())
                .build());
    }

    @PostMapping("/chat/start")
    public ResponseEntity<?> startChat(
            @RequestHeader("X-API-Key") String apiKey,
            @RequestHeader("X-Customer-Session") String customerSession,
            @Valid @RequestBody SendMessageRequest firstMessage) {

        // Rate limiting - max 60 messages per minute
        if (!rateLimitService.allowMessage(customerSession)) {
            log.warn("Rate limit exceeded for messages from session: {}", customerSession);
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(new ErrorResponse(429, "Zbyt wiele wiadomości. Spróbuj ponownie za chwilę."));
        }

        log.info("Start chat request - Session: {}, Message: {}", customerSession, firstMessage.getContent());

        ChatSession session = chatService.startChatSession(customerSession, firstMessage.getContent());
        return ResponseEntity.ok(mapToResponse(session));
    }

    @PostMapping("/chat/{chatSessionId}/messages")
    public ResponseEntity<?> sendMessage(
            @RequestHeader("X-API-Key") String apiKey,
            @RequestHeader("X-Customer-Session") String customerSession,
            @PathVariable Long chatSessionId,
            @Valid @RequestBody SendMessageRequest request) {


        if (!rateLimitService.allowMessage(customerSession)) {
            log.warn("Rate limit exceeded for messages from session: {}", customerSession);
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(new ErrorResponse(429, "Zbyt wiele wiadomości. Spróbuj ponownie za chwilę."));
        }

        Message message = chatService.sendCustomerMessage(
                chatSessionId, customerSession, request.getContent(), request.getMessageType());

        return ResponseEntity.ok(mapMessageToResponse(message, "Gość"));
    }

    // Pomocniczy rekord dla błędów
    private record ErrorResponse(int status, String message) {}

    @GetMapping("/chat/{chatSessionId}/messages")
    public ResponseEntity<List<MessageResponse>> getMessages(
            @RequestHeader("X-API-Key") String apiKey,
            @RequestHeader("X-Customer-Session") String customerSession,
            @PathVariable Long chatSessionId) {

        List<Message> messages = chatService.getMessagesForSession(chatSessionId);
        List<MessageResponse> responses = messages.stream()
                .map(m -> mapMessageToResponse(m, "Gość"))
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @PostMapping("/chat/{chatSessionId}/rate")
    public ResponseEntity<Void> rateChat(
            @RequestHeader("X-API-Key") String apiKey,
            @RequestHeader("X-Customer-Session") String customerSession,
            @PathVariable Long chatSessionId,
            @Valid @RequestBody RateChatRequest request) {

        chatService.rateChatSession(chatSessionId, customerSession, request.getRating(), request.getComment());
        return ResponseEntity.ok().build();
    }

    private String getClientIpAddress(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private ChatSessionResponse mapToResponse(ChatSession session) {
        return ChatSessionResponse.builder()
                .id(session.getId())
                .status(session.getStatus())
                .startedAt(session.getStartedAt())
                .customer(ChatSessionResponse.CustomerInfo.builder()
                        .id(session.getCustomer().getId())
                        .displayName(session.getCustomer().getDisplayName())
                        .pageUrl(session.getCustomer().getPageUrl())
                        .build())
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
