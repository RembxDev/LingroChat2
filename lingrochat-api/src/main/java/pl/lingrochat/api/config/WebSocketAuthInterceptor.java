package pl.lingrochat.api.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import pl.lingrochat.security.jwt.JwtTokenProvider;
import pl.lingrochat.security.principal.UserPrincipal;
import pl.lingrochat.security.service.CustomUserDetailsService;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Interceptor dla WebSocket - autoryzacja i kontrola dostępu (ACL).
 * Sprawdza JWT przy CONNECT i weryfikuje uprawnienia przy SUBSCRIBE/SEND.
 */
@Configuration
@Order(Ordered.HIGHEST_PRECEDENCE + 99)
@RequiredArgsConstructor
@Slf4j
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    private final JwtTokenProvider jwtTokenProvider;
    private final CustomUserDetailsService userDetailsService;

    // Wzorce dla kanałów organizacji (panel dashboard)
    private static final Pattern ORG_CHANNEL_PATTERN = Pattern.compile("/topic/organization\\.(\\d+).*");
    // Wzorce dla kanałów czatu
    private static final Pattern CHAT_CHANNEL_PATTERN = Pattern.compile("/topic/chat\\.(\\d+).*");
    private static final Pattern CHAT_APP_PATTERN = Pattern.compile("/app/chat/(\\d+)/.*");

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        if (accessor == null) {
            return message;
        }

        StompCommand command = accessor.getCommand();

        if (command == null) {
            return message;
        }

        switch (command) {
            case CONNECT:
                handleConnect(accessor);
                break;
            case SUBSCRIBE:
                handleSubscribe(accessor);
                break;
            case SEND:
                handleSend(accessor);
                break;
            default:
                break;
        }

        return message;
    }

    /**
     * Autoryzacja przy połączeniu WebSocket.
     * Dla dashboardu wymaga JWT, dla widgetu dozwolone bez tokena.
     */
    private void handleConnect(StompHeaderAccessor accessor) {
        List<String> authHeaders = accessor.getNativeHeader("Authorization");

        log.debug("WebSocket CONNECT - Auth headers present: {}", authHeaders != null && !authHeaders.isEmpty());

        if (authHeaders != null && !authHeaders.isEmpty()) {
            String authHeader = authHeaders.get(0);
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7);

                try {
                    if (jwtTokenProvider.validateToken(token)) {
                        Long userId = jwtTokenProvider.getUserIdFromToken(token);
                        UserDetails userDetails = userDetailsService.loadUserById(userId);

                        UsernamePasswordAuthenticationToken authentication =
                                new UsernamePasswordAuthenticationToken(
                                        userDetails, null, userDetails.getAuthorities());

                        // KLUCZOWE: Ustaw accessor jako mutowalny przed ustawieniem użytkownika
                        accessor.setLeaveMutable(true);
                        accessor.setUser(authentication);

                        log.info("WebSocket authenticated for user: {} (org: {}, session: {})",
                                userId,
                                userDetails instanceof UserPrincipal up ? up.getOrganizationId() : "?",
                                accessor.getSessionId());
                    } else {
                        log.warn("WebSocket CONNECT - Invalid JWT token");
                    }
                } catch (Exception e) {
                    log.warn("WebSocket authentication failed: {}", e.getMessage());
                }
            } else {
                log.debug("WebSocket CONNECT - Auth header doesn't start with Bearer");
            }
        } else {
            log.debug("WebSocket CONNECT - No auth headers (widget connection)");
        }
    }

    /**
     * Kontrola dostępu przy subskrypcji kanałów.
     * Agent może subskrybować tylko kanały swojej organizacji.
     */
    private void handleSubscribe(StompHeaderAccessor accessor) {
        String destination = accessor.getDestination();
        if (destination == null) return;

        log.debug("WebSocket SUBSCRIBE to {} (session: {})", destination, accessor.getSessionId());

        UserPrincipal principal = getPrincipal(accessor);

        // Sprawdź kanały organizacji (wymaga auth)
        Matcher orgMatcher = ORG_CHANNEL_PATTERN.matcher(destination);
        if (orgMatcher.matches()) {
            if (principal == null) {
                log.warn("Unauthorized subscribe attempt to organization channel: {} (session: {}, user from accessor: {})",
                        destination, accessor.getSessionId(), accessor.getUser());
                throw new SecurityException("Wymagane uwierzytelnienie dla kanałów organizacji");
            }

            Long channelOrgId = Long.parseLong(orgMatcher.group(1));
            if (!channelOrgId.equals(principal.getOrganizationId())) {
                log.warn("User {} tried to subscribe to foreign organization channel: {}",
                        principal.getId(), destination);
                throw new SecurityException("Brak dostępu do kanału innej organizacji");
            }

            log.info("Agent {} subscribed to organization channel: {}", principal.getId(), destination);
        }

        // Kanały czatu - dozwolone dla wszystkich (widget i dashboard)
    }

    /**
     * Kontrola dostępu przy wysyłaniu wiadomości.
     */
    private void handleSend(StompHeaderAccessor accessor) {
        String destination = accessor.getDestination();
        if (destination == null) return;

        UserPrincipal principal = getPrincipal(accessor);

        // Endpointy agenta wymagają auth
        if (destination.contains("/agent-typing") || destination.contains("/agent-message")) {
            if (principal == null) {
                log.warn("Unauthorized send attempt to agent endpoint: {}", destination);
                throw new SecurityException("Wymagane uwierzytelnienie dla akcji agenta");
            }
        }

        // Endpointy klienta są publiczne (widget)
    }

    /**
     * Pobiera UserPrincipal z sesji WebSocket.
     * Użytkownik jest ustawiany podczas CONNECT i propagowany do następnych wiadomości.
     */
    private UserPrincipal getPrincipal(StompHeaderAccessor accessor) {
        // Najpierw spróbuj pobrać bezpośrednio z accessor
        Principal user = accessor.getUser();

        log.debug("getPrincipal - accessor.getUser(): {}, session: {}",
                user != null ? user.getClass().getSimpleName() : "null",
                accessor.getSessionId());

        if (user == null) {
            // Spróbuj z atrybutów sesji
            Map<String, Object> sessionAttrs = accessor.getSessionAttributes();
            if (sessionAttrs != null) {
                log.debug("getPrincipal - sessionAttributes keys: {}", sessionAttrs.keySet());
                Object simpUser = sessionAttrs.get(SimpMessageHeaderAccessor.USER_HEADER);
                if (simpUser instanceof Principal) {
                    user = (Principal) simpUser;
                    log.debug("getPrincipal - found user in session attributes");
                }
            }
        }

        if (user instanceof UsernamePasswordAuthenticationToken auth) {
            if (auth.getPrincipal() instanceof UserPrincipal userPrincipal) {
                log.debug("getPrincipal - returning UserPrincipal for user: {}", userPrincipal.getId());
                return userPrincipal;
            }
        }

        log.debug("getPrincipal - no principal found for session: {}", accessor.getSessionId());
        return null;
    }
}
