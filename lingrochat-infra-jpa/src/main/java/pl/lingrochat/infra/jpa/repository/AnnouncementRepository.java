package pl.lingrochat.infra.jpa.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pl.lingrochat.core.entity.Announcement;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {

    /**
     * Pobiera aktywne ogłoszenia dla organizacji, które nie wygasły.
     */
    @Query("SELECT a FROM Announcement a LEFT JOIN FETCH a.author WHERE a.organization.id = :orgId " +
           "AND a.active = true " +
           "AND (a.expiresAt IS NULL OR a.expiresAt > :now) " +
           "ORDER BY a.priority DESC, a.createdAt DESC")
    List<Announcement> findActiveByOrganizationId(
            @Param("orgId") Long organizationId,
            @Param("now") LocalDateTime now
    );

    /**
     * Pobiera wszystkie ogłoszenia organizacji (dla admina).
     */
    @Query("SELECT a FROM Announcement a LEFT JOIN FETCH a.author WHERE a.organization.id = :orgId ORDER BY a.createdAt DESC")
    List<Announcement> findAllByOrganizationId(@Param("orgId") Long organizationId);

    /**
     * Pobiera ogłoszenie tylko jeśli należy do danej organizacji.
     */
    Optional<Announcement> findByIdAndOrganizationId(Long id, Long organizationId);

    /**
     * Liczy aktywne ogłoszenia.
     */
    @Query("SELECT COUNT(a) FROM Announcement a WHERE a.organization.id = :orgId " +
           "AND a.active = true " +
           "AND (a.expiresAt IS NULL OR a.expiresAt > :now)")
    long countActiveByOrganizationId(@Param("orgId") Long organizationId, @Param("now") LocalDateTime now);
}
