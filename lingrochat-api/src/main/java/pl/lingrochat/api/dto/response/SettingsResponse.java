package pl.lingrochat.api.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SettingsResponse {
    private String widgetColor;
    private String welcomeMessage;
    private String organizationName;
    private String domain;
}
