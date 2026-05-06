package pl.lingrochat.api.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Data;
import pl.lingrochat.core.entity.enums.AnnouncementPriority;

import java.time.LocalDateTime;

@Data
public class UpdateAnnouncementRequest {

    @Size(max = 200, message = "Tytuł może mieć max 200 znaków")
    private String title;

    @Size(max = 5000, message = "Treść może mieć max 5000 znaków")
    private String content;

    private AnnouncementPriority priority;

    private LocalDateTime expiresAt;

    private Boolean active;
}
