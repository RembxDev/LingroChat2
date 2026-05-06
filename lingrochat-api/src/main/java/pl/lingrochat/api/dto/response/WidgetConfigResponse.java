package pl.lingrochat.api.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WidgetConfigResponse {
    private String organizationName;
    private String widgetColor;
    private String welcomeMessage;
    private boolean agentsAvailable;
}
