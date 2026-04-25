package pl.lingrochat.core.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.lingrochat.core.entity.Announcement;
import pl.lingrochat.core.entity.Organization;
import pl.lingrochat.core.entity.User;
import pl.lingrochat.core.entity.enums.AnnouncementPriority;
import pl.lingrochat.core.exception.ResourceNotFoundException;
import pl.lingrochat.infra.jpa.repository.AnnouncementRepository;
import pl.lingrochat.infra.jpa.repository.OrganizationRepository;
import pl.lingrochat.infra.jpa.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Serwis do zarządzania ogłoszeniami organizacji.
 * Tylko administratorzy mogą tworzyć i edytować ogłoszenia.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class AnnouncementService {

    private final AnnouncementRepository announcementRepository;
    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;

    /**
     * Pobiera aktywne ogłoszenia dla organizacji (dla wszystkich użytkowników).
     */
    @Transactional(readOnly = true)
    public List<Announcement> getActiveAnnouncements(Long organizationId) {
        return announcementRepository.findActiveByOrganizationId(organizationId, LocalDateTime.now());
    }

    /**
     * Pobiera wszystkie ogłoszenia organizacji (dla admina).
     */
    @Transactional(readOnly = true)
    public List<Announcement> getAllAnnouncements(Long organizationId) {
        return announcementRepository.findAllByOrganizationId(organizationId);
    }

    /**
     * Pobiera pojedyncze ogłoszenie.
     */
    @Transactional(readOnly = true)
    public Announcement getAnnouncement(Long announcementId, Long organizationId) {
        return announcementRepository.findByIdAndOrganizationId(announcementId, organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Ogłoszenie nie znalezione"));
    }

    /**
     * Tworzy nowe ogłoszenie (tylko admin).
     */
    public Announcement createAnnouncement(Long authorId, Long organizationId,
                                           String title, String content,
                                           AnnouncementPriority priority,
                                           LocalDateTime expiresAt) {
        User author = userRepository.findById(authorId)
                .orElseThrow(() -> new ResourceNotFoundException("Użytkownik nie znaleziony"));

        Organization organization = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Organizacja nie znaleziona"));

        Announcement announcement = Announcement.builder()
                .organization(organization)
                .author(author)
                .title(title)
                .content(content)
                .priority(priority != null ? priority : AnnouncementPriority.NORMAL)
                .expiresAt(expiresAt)
                .active(true)
                .build();

        Announcement saved = announcementRepository.save(announcement);
        log.info("Admin {} utworzył ogłoszenie: {} dla organizacji {}",
                authorId, saved.getId(), organizationId);
        return saved;
    }

    /**
     * Aktualizuje ogłoszenie (tylko admin).
     */
    public Announcement updateAnnouncement(Long announcementId, Long organizationId,
                                           String title, String content,
                                           AnnouncementPriority priority,
                                           LocalDateTime expiresAt,
                                           Boolean active) {
        Announcement announcement = getAnnouncement(announcementId, organizationId);

        if (title != null) {
            announcement.setTitle(title);
        }
        if (content != null) {
            announcement.setContent(content);
        }
        if (priority != null) {
            announcement.setPriority(priority);
        }
        if (expiresAt != null) {
            announcement.setExpiresAt(expiresAt);
        }
        if (active != null) {
            announcement.setActive(active);
        }

        Announcement saved = announcementRepository.save(announcement);
        log.debug("Zaktualizowano ogłoszenie: {}", announcementId);
        return saved;
    }

    /**
     * Dezaktywuje ogłoszenie (ukrywa bez usuwania).
     */
    public Announcement deactivateAnnouncement(Long announcementId, Long organizationId) {
        Announcement announcement = getAnnouncement(announcementId, organizationId);
        announcement.setActive(false);
        return announcementRepository.save(announcement);
    }

    /**
     * Usuwa ogłoszenie.
     */
    public void deleteAnnouncement(Long announcementId, Long organizationId) {
        Announcement announcement = getAnnouncement(announcementId, organizationId);
        announcementRepository.delete(announcement);
        log.info("Usunięto ogłoszenie: {} z organizacji {}", announcementId, organizationId);
    }

    /**
     * Liczy aktywne ogłoszenia.
     */
    @Transactional(readOnly = true)
    public long countActiveAnnouncements(Long organizationId) {
        return announcementRepository.countActiveByOrganizationId(organizationId, LocalDateTime.now());
    }
}
