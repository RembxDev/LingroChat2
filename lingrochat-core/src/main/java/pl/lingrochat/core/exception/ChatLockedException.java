package pl.lingrochat.core.exception;

/**
 * Wyjątek rzucany gdy agent próbuje pisać w czacie,
 * który jest już obsługiwany przez innego agenta.
 */
public class ChatLockedException extends RuntimeException {

    private final Long chatSessionId;
    private final String assignedAgentName;

    public ChatLockedException(Long chatSessionId, String assignedAgentName) {
        super("Czat #" + chatSessionId + " jest już obsługiwany przez agenta: " + assignedAgentName);
        this.chatSessionId = chatSessionId;
        this.assignedAgentName = assignedAgentName;
    }

    public Long getChatSessionId() {
        return chatSessionId;
    }

    public String getAssignedAgentName() {
        return assignedAgentName;
    }
}
