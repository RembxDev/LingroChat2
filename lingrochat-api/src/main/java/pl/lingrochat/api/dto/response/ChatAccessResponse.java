package pl.lingrochat.api.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response z informacją o dostępie agenta do czatu.
 * Określa czy agent może pisać (canWrite) czy tylko oglądać (isReadOnly).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatAccessResponse {

    private Long chatSessionId;

    /**
     * Czy agent może pisać w tym czacie
     */
    private boolean canWrite;

    /**
     * Czy czat jest tylko do odczytu dla tego agenta (odwrotność canWrite)
     */
    private boolean isReadOnly;

    /**
     * ID agenta przypisanego do czatu (null jeśli nikt nie jest przypisany)
     */
    private Long assignedAgentId;

    /**
     * Nazwa agenta przypisanego do czatu
     */
    private String assignedAgentName;

    /**
     * Status czatu (PENDING, ACTIVE, CLOSED)
     */
    private String status;
}
