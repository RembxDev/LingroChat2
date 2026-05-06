package pl.lingrochat.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SendMessageRequest {

    @NotBlank(message = "Tresc wiadomosci jest wymagana")
    @Size(max = 1000, message = "Wiadomość nie może być dłuższa niż 1000 znaków")
    private String content;

    @Size(max = 50, message = "Typ wiadomości nie może być dłuższy niż 50 znaków")
    private String messageType;
}
