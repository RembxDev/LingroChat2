package pl.lingrochat.core.port;

import java.util.List;
import java.util.Map;

/**
 * Port dla zarządzania obecnością online użytkowników
 */
public interface PresenceStore {

    /**
     * Status agenta
     */
    enum AgentStatus {
        ONLINE,
        AWAY,
        BUSY,
        OFFLINE
    }

    /**
     * Rejestruje agenta jako online
     */
    void setAgentOnline(Long organizationId, Long agentId, String agentName);

    /**
     * Ustawia agenta jako offline
     */
    void setAgentOffline(Long organizationId, Long agentId);

    /**
     * Ustawia status agenta
     */
    void setAgentStatus(Long agentId, AgentStatus status);

    /**
     * Pobiera listę online agentów dla organizacji
     */
    List<Map<String, String>> getOnlineAgents(Long organizationId);

    /**
     * Pobiera liczbę online agentów
     */
    int getOnlineAgentCount(Long organizationId);

    /**
     * Rejestruje klienta jako online
     */
    void setCustomerOnline(Long organizationId, String customerSessionId);

    /**
     * Ustawia klienta jako offline
     */
    void setCustomerOffline(Long organizationId, String customerSessionId);

    /**
     * Pobiera liczbę online klientów
     */
    int getOnlineCustomerCount(Long organizationId);

    /**
     * Odświeża heartbeat agenta
     */
    void refreshAgentHeartbeat(Long agentId);
}
