package pl.lingrochat.api.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RateChatRequest {

    @NotNull(message = "Ocena jest wymagana")
    @Min(value = 1, message = "Ocena musi być od 1 do 5")
    @Max(value = 5, message = "Ocena musi być od 1 do 5")
    private Integer rating;

    private String comment;
}
