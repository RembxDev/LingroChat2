package pl.lingrochat.core.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.lingrochat.core.entity.Organization;
import pl.lingrochat.core.entity.User;
import pl.lingrochat.core.entity.enums.ChatStatus;
import pl.lingrochat.core.entity.enums.UserRole;
import pl.lingrochat.core.exception.ResourceNotFoundException;
import pl.lingrochat.core.port.ChatSessionRepository;
import pl.lingrochat.core.port.OrganizationRepository;
import pl.lingrochat.core.port.UserRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TeamService {

    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final ChatSessionRepository chatSessionRepository;

    public List<User> getTeamMembers(Long organizationId) {
        return userRepository.findByOrganizationId(organizationId);
    }

    @Transactional
    public User addTeamMember(Long organizationId, String email, String passwordHash,
                               String firstName, String lastName, UserRole role) {
        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Użytkownik z tym adresem email już istnieje");
        }

        Organization organization = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Organizacja", organizationId));

        User user = User.builder()
                .organization(organization)
                .email(email)
                .passwordHash(passwordHash)
                .firstName(firstName)
                .lastName(lastName)
                .role(role != null ? role : UserRole.AGENT)
                .build();

        return userRepository.save(user);
    }

    @Transactional
    public User updateTeamMember(Long memberId, Long organizationId,
                                  String firstName, String lastName, UserRole role) {
        User user = userRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("Użytkownik", memberId));

        if (!user.getOrganization().getId().equals(organizationId)) {
            throw new IllegalArgumentException("Brak dostępu do tego użytkownika");
        }

        if (firstName != null) {
            user.setFirstName(firstName);
        }
        if (lastName != null) {
            user.setLastName(lastName);
        }
        if (role != null) {
            user.setRole(role);
        }

        return userRepository.save(user);
    }

    @Transactional
    public void removeTeamMember(Long memberId, Long organizationId, Long currentUserId) {
        User user = userRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("Użytkownik", memberId));

        if (!user.getOrganization().getId().equals(organizationId)) {
            throw new IllegalArgumentException("Brak dostępu do tego użytkownika");
        }

        if (user.getId().equals(currentUserId)) {
            throw new IllegalArgumentException("Nie możesz usunąć samego siebie");
        }

        userRepository.delete(user);
    }

    public int getActiveChatsCount(Long userId) {
        return chatSessionRepository.findByAssignedAgentIdAndStatus(userId, ChatStatus.ACTIVE).size();
    }

    public int getTotalChatsCount(Long userId) {
        return chatSessionRepository.findByAssignedAgentIdAndStatus(userId, ChatStatus.CLOSED).size() +
               chatSessionRepository.findByAssignedAgentIdAndStatus(userId, ChatStatus.ACTIVE).size();
    }
}
