package pl.lingrochat.api.controller.rest;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import pl.lingrochat.core.port.ChatSessionCache;
import pl.lingrochat.core.port.PresenceStore;
import pl.lingrochat.security.principal.UserPrincipal;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/presence")
@RequiredArgsConstructor
public class PresenceController {

    private final PresenceStore presenceStore;
    private final ChatSessionCache chatSessionCache;

    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getPresenceStatus(
            @AuthenticationPrincipal UserPrincipal userPrincipal) {

        Long organizationId = userPrincipal.getOrganizationId();

        Map<String, Object> status = new HashMap<>();
        status.put("onlineAgents", presenceStore.getOnlineAgents(organizationId));
        status.put("onlineAgentCount", presenceStore.getOnlineAgentCount(organizationId));
        status.put("onlineCustomerCount", presenceStore.getOnlineCustomerCount(organizationId));
        status.put("activeChatsCount", chatSessionCache.getActiveSessionCount(organizationId));

        return ResponseEntity.ok(status);
    }

    @GetMapping("/active-chats")
    public ResponseEntity<List<ChatSessionCache.ActiveChatSession>> getActiveChats(
            @AuthenticationPrincipal UserPrincipal userPrincipal) {

        Long organizationId = userPrincipal.getOrganizationId();
        List<ChatSessionCache.ActiveChatSession> activeSessions =
                chatSessionCache.getActiveSessionsForOrganization(organizationId);

        return ResponseEntity.ok(activeSessions);
    }

    @PostMapping("/agent/online")
    public ResponseEntity<Void> setAgentOnline(
            @AuthenticationPrincipal UserPrincipal userPrincipal) {

        presenceStore.setAgentOnline(
                userPrincipal.getOrganizationId(),
                userPrincipal.getId(),
                userPrincipal.getFullName()
        );

        return ResponseEntity.ok().build();
    }

    @PostMapping("/agent/offline")
    public ResponseEntity<Void> setAgentOffline(
            @AuthenticationPrincipal UserPrincipal userPrincipal) {

        presenceStore.setAgentOffline(
                userPrincipal.getOrganizationId(),
                userPrincipal.getId()
        );

        return ResponseEntity.ok().build();
    }

    @PostMapping("/agent/status")
    public ResponseEntity<Void> setAgentStatus(
            @AuthenticationPrincipal UserPrincipal userPrincipal,
            @RequestParam String status) {

        PresenceStore.AgentStatus agentStatus = PresenceStore.AgentStatus.valueOf(status.toUpperCase());
        presenceStore.setAgentStatus(userPrincipal.getId(), agentStatus);

        return ResponseEntity.ok().build();
    }

    @PostMapping("/agent/heartbeat")
    public ResponseEntity<Void> heartbeat(
            @AuthenticationPrincipal UserPrincipal userPrincipal) {

        presenceStore.refreshAgentHeartbeat(userPrincipal.getId());
        return ResponseEntity.ok().build();
    }
}
