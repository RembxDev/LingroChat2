package pl.lingrochat.api.controller.rest;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import pl.lingrochat.api.dto.request.CreateNoteRequest;
import pl.lingrochat.api.dto.request.UpdateNoteRequest;
import pl.lingrochat.api.dto.response.NoteResponse;
import pl.lingrochat.api.service.NoteService;
import pl.lingrochat.core.entity.Note;
import pl.lingrochat.security.principal.UserPrincipal;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Kontroler dla prywatnych notatek użytkownika.
 * Każdy zalogowany użytkownik może zarządzać swoimi notatkami.
 */
@RestController
@RequestMapping("/api/notes")
@RequiredArgsConstructor
public class NoteController {

    private final NoteService noteService;

    /**
     * Pobiera wszystkie notatki zalogowanego użytkownika.
     */
    @GetMapping
    public ResponseEntity<List<NoteResponse>> getMyNotes(
            @AuthenticationPrincipal UserPrincipal principal) {

        List<Note> notes = noteService.getUserNotes(principal.getId());
        List<NoteResponse> response = notes.stream()
                .map(NoteResponse::from)
                .collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }

    /**
     * Pobiera pojedynczą notatkę.
     */
    @GetMapping("/{id}")
    public ResponseEntity<NoteResponse> getNote(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {

        Note note = noteService.getNote(id, principal.getId());
        return ResponseEntity.ok(NoteResponse.from(note));
    }

    /**
     * Tworzy nową notatkę.
     */
    @PostMapping
    public ResponseEntity<NoteResponse> createNote(
            @Valid @RequestBody CreateNoteRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {

        Note note = noteService.createNote(
                principal.getId(),
                request.getTitle(),
                request.getContent(),
                request.getColor()
        );

        return ResponseEntity.ok(NoteResponse.from(note));
    }

    /**
     * Aktualizuje notatkę.
     */
    @PutMapping("/{id}")
    public ResponseEntity<NoteResponse> updateNote(
            @PathVariable Long id,
            @Valid @RequestBody UpdateNoteRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {

        Note note = noteService.updateNote(
                id,
                principal.getId(),
                request.getTitle(),
                request.getContent(),
                request.getColor(),
                request.getPinned()
        );

        return ResponseEntity.ok(NoteResponse.from(note));
    }

    /**
     * Przełącza przypięcie notatki.
     */
    @PostMapping("/{id}/toggle-pin")
    public ResponseEntity<NoteResponse> togglePin(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {

        Note note = noteService.togglePin(id, principal.getId());
        return ResponseEntity.ok(NoteResponse.from(note));
    }

    /**
     * Usuwa notatkę.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteNote(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {

        noteService.deleteNote(id, principal.getId());
        return ResponseEntity.ok(Map.of("message", "Notatka usunięta"));
    }
}
