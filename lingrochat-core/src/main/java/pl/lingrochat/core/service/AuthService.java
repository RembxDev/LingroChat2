package pl.lingrochat.core.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.lingrochat.core.entity.Organization;
import pl.lingrochat.core.entity.User;
import pl.lingrochat.core.entity.enums.UserRole;
import pl.lingrochat.core.entity.enums.UserStatus;
import pl.lingrochat.core.port.OrganizationRepository;
import pl.lingrochat.core.port.UserRepository;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;

    @Transactional
    public User register(String organizationName, String domain, String email,
                         String passwordHash, String firstName, String lastName) {
        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email jest już zajęty");
        }

        if (organizationRepository.existsByName(organizationName)) {
            throw new IllegalArgumentException("Organizacja o tej nazwie już istnieje");
        }

        Organization organization = Organization.builder()
                .name(organizationName)
                .domain(domain)
                .build();
        organization = organizationRepository.save(organization);

        User user = User.builder()
                .organization(organization)
                .email(email)
                .passwordHash(passwordHash)
                .firstName(firstName)
                .lastName(lastName)
                .role(UserRole.ADMIN)
                .build();

        return userRepository.save(user);
    }

    @Transactional
    public User loginSuccess(String email) {
        User user = userRepository.findByEmailWithOrganization(email)
                .orElseThrow(() -> new IllegalArgumentException("Użytkownik nie znaleziony"));

        user.setStatus(UserStatus.ONLINE);
        user.setLastSeenAt(LocalDateTime.now());
        return userRepository.save(user);
    }

    public User findByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Użytkownik nie znaleziony"));
    }
}
