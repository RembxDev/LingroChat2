package pl.lingrochat.api.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Statystyki kolejki w czasie rzeczywistym z Redis.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QueueStatsResponse {

    /**
     * Liczba czatów oczekujących w kolejce
     */
    private long waitingCount;

    /**
     * Średni czas oczekiwania w sekundach
     */
    private long averageWaitTimeSeconds;

    /**
     * Liczba agentów online
     */
    private int onlineAgentsCount;

    /**
     * Liczba klientów online
     */
    private int onlineCustomersCount;
}
