package pl.lingrochat.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateNoteRequest {

    @NotBlank(message = "Tytuł jest wymagany")
    @Size(max = 200, message = "Tytuł może mieć max 200 znaków")
    private String title;

    @Size(max = 5000, message = "Treść może mieć max 5000 znaków")
    private String content;

    @Size(max = 20, message = "Kolor może mieć max 20 znaków")
    private String color;
}
