package pl.lingrochat.infra.jpa.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pl.lingrochat.core.entity.Note;

import java.util.List;
import java.util.Optional;

@Repository
public interface NoteRepository extends JpaRepository<Note, Long> {

    /**
     * Pobiera wszystkie notatki użytkownika, posortowane: najpierw przypięte, potem po dacie.
     */
    @Query("SELECT n FROM Note n WHERE n.user.id = :userId ORDER BY n.pinned DESC, n.updatedAt DESC")
    List<Note> findByUserIdOrderByPinnedDescUpdatedAtDesc(@Param("userId") Long userId);

    /**
     * Pobiera notatkę tylko jeśli należy do danego użytkownika.
     */
    Optional<Note> findByIdAndUserId(Long id, Long userId);

    /**
     * Liczy notatki użytkownika.
     */
    long countByUserId(Long userId);

    /**
     * Usuwa wszystkie notatki użytkownika.
     */
    void deleteAllByUserId(Long userId);
}
