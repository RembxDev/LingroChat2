package pl.lingrochat.api.controller.rest;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import pl.lingrochat.api.dto.request.AddTeamMemberRequest;
import pl.lingrochat.api.dto.request.UpdateTeamMemberRequest;
import pl.lingrochat.api.dto.response.TeamMemberResponse;
import pl.lingrochat.core.entity.User;
import pl.lingrochat.core.entity.enums.UserStatus;
import pl.lingrochat.core.port.PresenceStore;
import pl.lingrochat.core.service.TeamService;
import pl.lingrochat.security.principal.UserPrincipal;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/team")
@RequiredArgsConstructor
public class TeamController {

    private final TeamService teamService;
    private final PasswordEncoder passwordEncoder;
    private final PresenceStore presenceStore;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<TeamMemberResponse>> getTeamMembers(
            @AuthenticationPrincipal UserPrincipal principal) {

        Long orgId = principal.getOrganizationId();

        // Pobierz listę online agentów z Redis
        List<Map<String, String>> onlineAgents = presenceStore.getOnlineAgents(orgId);
        Set<Long> onlineAgentIds = onlineAgents.stream()
                .map(agent -> Long.parseLong(agent.get("id")))
                .collect(Collectors.toSet());

        List<TeamMemberResponse> members = teamService.getTeamMembers(orgId)
                .stream()
                .map(user -> mapToResponse(user, onlineAgentIds.contains(user.getId())))
                .collect(Collectors.toList());
        return ResponseEntity.ok(members);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TeamMemberResponse> addTeamMember(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody AddTeamMemberRequest request) {
        User user = teamService.addTeamMember(
                principal.getOrganizationId(),
                request.getEmail(),
                passwordEncoder.encode(request.getPassword()),
                request.getFirstName(),
                request.getLastName(),
                request.getRole()
        );
        return ResponseEntity.ok(mapToResponse(user));
    }

    @PutMapping("/{memberId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TeamMemberResponse> updateTeamMember(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long memberId,
            @Valid @RequestBody UpdateTeamMemberRequest request) {
        User user = teamService.updateTeamMember(
                memberId,
                principal.getOrganizationId(),
                request.getFirstName(),
                request.getLastName(),
                request.getRole()
        );
        return ResponseEntity.ok(mapToResponse(user));
    }

    @DeleteMapping("/{memberId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> removeTeamMember(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long memberId) {
        teamService.removeTeamMember(memberId, principal.getOrganizationId(), principal.getId());
        return ResponseEntity.ok().build();
    }

    private TeamMemberResponse mapToResponse(User user, boolean isOnline) {
        return TeamMemberResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .fullName(user.getFullName())
                .role(user.getRole())
                .status(isOnline ? UserStatus.ONLINE : UserStatus.OFFLINE)
                .avatarUrl(user.getAvatarUrl())
                .createdAt(user.getCreatedAt())
                .lastSeenAt(user.getLastSeenAt())
                .activeChats(teamService.getActiveChatsCount(user.getId()))
                .totalChats(teamService.getTotalChatsCount(user.getId()))
                .build();
    }

    private TeamMemberResponse mapToResponse(User user) {
        return mapToResponse(user, false);
    }
}
