package pl.lingrochat.core.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.lingrochat.core.entity.Note;
import pl.lingrochat.core.entity.User;
import pl.lingrochat.core.exception.ResourceNotFoundException;
import pl.lingrochat.infra.jpa.repository.NoteRepository;
import pl.lingrochat.infra.jpa.repository.UserRepository;

import java.util.List;

/**
 * Serwis do zarządzania prywatnymi notatkami użytkowników.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class NoteService {

    private final NoteRepository noteRepository;
    private final UserRepository userRepository;

    private static final int MAX_NOTES_PER_USER = 50;

    /**
     * Pobiera wszystkie notatki użytkownika.
     */
    @Transactional(readOnly = true)
    public List<Note> getUserNotes(Long userId) {
        return noteRepository.findByUserIdOrderByPinnedDescUpdatedAtDesc(userId);
    }

    /**
     * Pobiera pojedynczą notatkę użytkownika.
     */
    @Transactional(readOnly = true)
    public Note getNote(Long noteId, Long userId) {
        return noteRepository.findByIdAndUserId(noteId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notatka nie znaleziona"));
    }

    /**
     * Tworzy nową notatkę.
     */
    public Note createNote(Long userId, String title, String content, String color) {
        // Sprawdź limit notatek
        long count = noteRepository.countByUserId(userId);
        if (count >= MAX_NOTES_PER_USER) {
            throw new IllegalStateException("Osiągnięto maksymalną liczbę notatek (" + MAX_NOTES_PER_USER + ")");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Użytkownik nie znaleziony"));

        Note note = Note.builder()
                .user(user)
                .title(title)
                .content(content)
                .color(color != null ? color : "blue")
                .pinned(false)
                .build();

        Note saved = noteRepository.save(note);
        log.info("Użytkownik {} utworzył notatkę: {}", userId, saved.getId());
        return saved;
    }

    /**
     * Aktualizuje notatkę.
     */
    public Note updateNote(Long noteId, Long userId, String title, String content, String color, Boolean pinned) {
        Note note = getNote(noteId, userId);

        if (title != null) {
            note.setTitle(title);
        }
        if (content != null) {
            note.setContent(content);
        }
        if (color != null) {
            note.setColor(color);
        }
        if (pinned != null) {
            note.setPinned(pinned);
        }

        Note saved = noteRepository.save(note);
        log.debug("Zaktualizowano notatkę: {}", noteId);
        return saved;
    }

    /**
     * Przełącza przypięcie notatki.
     */
    public Note togglePin(Long noteId, Long userId) {
        Note note = getNote(noteId, userId);
        note.setPinned(!note.isPinned());
        return noteRepository.save(note);
    }

    /**
     * Usuwa notatkę.
     */
    public void deleteNote(Long noteId, Long userId) {
        Note note = getNote(noteId, userId);
        noteRepository.delete(note);
        log.info("Użytkownik {} usunął notatkę: {}", userId, noteId);
    }
}
