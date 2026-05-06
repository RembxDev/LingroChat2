package pl.lingrochat.api.dto.response;

import lombok.Builder;
import lombok.Data;
import pl.lingrochat.core.entity.Announcement;
import pl.lingrochat.core.entity.enums.AnnouncementPriority;

import java.time.LocalDateTime;

@Data
@Builder
public class AnnouncementResponse {
    private Long id;
    private String title;
    private String content;
    private AnnouncementPriority priority;
    private boolean active;
    private LocalDateTime expiresAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String authorName;

    public static AnnouncementResponse from(Announcement announcement) {
        String authorName = "Administrator";
        if (announcement.getAuthor() != null) {
            String firstName = announcement.getAuthor().getFirstName();
            String lastName = announcement.getAuthor().getLastName();
            if (firstName != null || lastName != null) {
                authorName = (firstName != null ? firstName : "") +
                            (lastName != null ? " " + lastName : "");
                authorName = authorName.trim();
            }
        }

        return AnnouncementResponse.builder()
                .id(announcement.getId())
                .title(announcement.getTitle())
                .content(announcement.getContent())
                .priority(announcement.getPriority())
                .active(announcement.isActive())
                .expiresAt(announcement.getExpiresAt())
                .createdAt(announcement.getCreatedAt())
                .updatedAt(announcement.getUpdatedAt())
                .authorName(authorName)
                .build();
    }
}
