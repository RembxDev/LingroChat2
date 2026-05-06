package pl.lingrochat.api.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WidgetInitResponse {
    private String customerSessionId;
    private Long chatSessionId;
    private WidgetConfigResponse config;
}
