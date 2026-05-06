package pl.lingrochat.core.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pl.lingrochat.core.entity.ChatSession;
import pl.lingrochat.core.entity.Message;
import pl.lingrochat.core.entity.User;
import pl.lingrochat.core.entity.enums.ChatStatus;
import pl.lingrochat.core.entity.enums.SenderType;
import pl.lingrochat.core.port.ChatSessionRepository;
import pl.lingrochat.core.port.MessageRepository;
import pl.lingrochat.core.port.UserRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final ChatSessionRepository chatSessionRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;

    /**
     * Pobiera główne statystyki analityczne
     */
    public AnalyticsData getAnalytics(Long organizationId, int days) {
        LocalDateTime endDate = LocalDateTime.now();
        LocalDateTime startDate = endDate.minusDays(days);
        LocalDateTime prevStartDate = startDate.minusDays(days);
        LocalDateTime prevEndDate = startDate;

        List<ChatSession> sessions = chatSessionRepository
                .findByOrganizationIdAndStartedAtBetween(organizationId, startDate, endDate);

        List<Message> messages = messageRepository
                .findByOrganizationIdAndCreatedAtBetween(organizationId, startDate, endDate);

        List<ChatSession> prevSessions = chatSessionRepository
                .findByOrganizationIdAndStartedAtBetween(organizationId, prevStartDate, prevEndDate);

        long prevMessages = messageRepository
                .countByOrganizationIdAndCreatedAtBetween(organizationId, prevStartDate, prevEndDate);

        long totalConversations = sessions.size();
        long totalMessages = messages.size();
        double avgResponseTime = calculateAverageResponseTime(sessions);
        double satisfactionScore = calculateSatisfactionScore(sessions);
        double resolutionRate = calculateResolutionRate(sessions);

        double conversationsChange = calculatePercentageChange(prevSessions.size(), totalConversations);
        double messagesChange = calculatePercentageChange(prevMessages, totalMessages);
        double prevAvgResponseTime = calculateAverageResponseTime(prevSessions);
        double responseTimeChange = calculatePercentageChange(prevAvgResponseTime, avgResponseTime);
        double prevSatisfaction = calculateSatisfactionScore(prevSessions);
        double satisfactionChange = satisfactionScore - prevSatisfaction;

        return new AnalyticsData(
                totalConversations,
                totalMessages,
                avgResponseTime,
                satisfactionScore,
                resolutionRate,
                conversationsChange,
                messagesChange,
                responseTimeChange,
                satisfactionChange,
                calculateDailyStats(sessions, messages, days),
                calculateHourlyStats(sessions),
                calculateAgentPerformance(organizationId, sessions, startDate, endDate),
                calculateConversationsByChannel(sessions),
                calculateTopTopics(sessions),
                calculateResponseTimeStats(sessions)
        );
    }

    private double calculateAverageResponseTime(List<ChatSession> sessions) {
        return sessions.stream()
                .map(ChatSession::getResponseTimeSeconds)
                .filter(Objects::nonNull)
                .mapToLong(Long::longValue)
                .average()
                .orElse(0.0);
    }

    private double calculateSatisfactionScore(List<ChatSession> sessions) {
        return sessions.stream()
                .filter(s -> s.getRating() != null)
                .mapToInt(ChatSession::getRating)
                .average()
                .orElse(0.0);
    }

    private double calculateResolutionRate(List<ChatSession> sessions) {
        if (sessions.isEmpty()) return 0.0;
        long resolved = sessions.stream()
                .filter(s -> s.getStatus() == ChatStatus.CLOSED)
                .count();
        return (double) resolved / sessions.size() * 100;
    }

    private double calculatePercentageChange(double previous, double current) {
        if (previous == 0) return current > 0 ? 100 : 0;
        return ((current - previous) / previous) * 100;
    }

    private List<DailyStats> calculateDailyStats(List<ChatSession> sessions, List<Message> messages, int days) {
        List<DailyStats> stats = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        for (int i = days - 1; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            String dateStr = date.format(formatter);

            List<ChatSession> daySessions = sessions.stream()
                    .filter(s -> s.getStartedAt().toLocalDate().equals(date))
                    .collect(Collectors.toList());

            long dayMessages = messages.stream()
                    .filter(m -> m.getCreatedAt().toLocalDate().equals(date))
                    .count();

            long resolved = daySessions.stream()
                    .filter(s -> s.getStatus() == ChatStatus.CLOSED)
                    .count();

            double avgResponse = daySessions.stream()
                    .map(ChatSession::getResponseTimeSeconds)
                    .filter(Objects::nonNull)
                    .mapToLong(Long::longValue)
                    .average()
                    .orElse(0.0);

            stats.add(new DailyStats(dateStr, daySessions.size(), dayMessages, resolved, avgResponse));
        }

        return stats;
    }

    private List<HourlyStats> calculateHourlyStats(List<ChatSession> sessions) {
        Map<Integer, List<ChatSession>> byHour = sessions.stream()
                .collect(Collectors.groupingBy(s -> s.getStartedAt().getHour()));

        List<HourlyStats> stats = new ArrayList<>();
        for (int hour = 0; hour < 24; hour++) {
            List<ChatSession> hourSessions = byHour.getOrDefault(hour, Collections.emptyList());

            double avgWait = hourSessions.stream()
                    .map(ChatSession::getResponseTimeSeconds)
                    .filter(Objects::nonNull)
                    .mapToLong(Long::longValue)
                    .average()
                    .orElse(0.0);

            stats.add(new HourlyStats(hour, hourSessions.size(), avgWait));
        }

        return stats;
    }

    private List<AgentPerformance> calculateAgentPerformance(Long organizationId,
                                                              List<ChatSession> sessions,
                                                              LocalDateTime startDate,
                                                              LocalDateTime endDate) {
        List<User> agents = userRepository.findByOrganizationId(organizationId);

        return agents.stream().map(agent -> {
            List<ChatSession> agentSessions = sessions.stream()
                    .filter(s -> s.getAssignedAgent() != null && s.getAssignedAgent().getId().equals(agent.getId()))
                    .collect(Collectors.toList());

            long agentMessages = messageRepository.countByAgentIdAndCreatedAtBetween(
                    agent.getId(), startDate, endDate);

            double avgResponse = agentSessions.stream()
                    .map(ChatSession::getResponseTimeSeconds)
                    .filter(Objects::nonNull)
                    .mapToLong(Long::longValue)
                    .average()
                    .orElse(0.0);

            double satisfaction = agentSessions.stream()
                    .filter(s -> s.getRating() != null)
                    .mapToInt(ChatSession::getRating)
                    .average()
                    .orElse(0.0);

            return new AgentPerformance(
                    agent.getId(),
                    agent.getFullName(),
                    agent.getAvatarUrl(),
                    agentSessions.size(),
                    avgResponse,
                    satisfaction,
                    agentMessages
            );
        }).sorted((a, b) -> Long.compare(b.handledChats(), a.handledChats()))
          .collect(Collectors.toList());
    }

    private Map<String, Long> calculateConversationsByChannel(List<ChatSession> sessions) {
        return sessions.stream()
                .collect(Collectors.groupingBy(
                        s -> s.getChannel() != null ? s.getChannel() : "web",
                        Collectors.counting()
                ));
    }

    private List<TopicStats> calculateTopTopics(List<ChatSession> sessions) {
        Map<String, Long> topicCounts = sessions.stream()
                .filter(s -> s.getTags() != null && !s.getTags().isEmpty())
                .flatMap(s -> Arrays.stream(s.getTags().split(",")))
                .map(String::trim)
                .filter(t -> !t.isEmpty())
                .collect(Collectors.groupingBy(t -> t, Collectors.counting()));

        long total = topicCounts.values().stream().mapToLong(Long::longValue).sum();

        if (topicCounts.isEmpty()) {
            return List.of(new TopicStats("Ogólne", sessions.size(), 100));
        }

        return topicCounts.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .limit(10)
                .map(e -> new TopicStats(e.getKey(), e.getValue(),
                        total > 0 ? (double) e.getValue() / total * 100 : 0))
                .collect(Collectors.toList());
    }

    private ResponseTimeStats calculateResponseTimeStats(List<ChatSession> sessions) {
        List<Long> responseTimes = sessions.stream()
                .map(ChatSession::getResponseTimeSeconds)
                .filter(Objects::nonNull)
                .sorted()
                .collect(Collectors.toList());

        if (responseTimes.isEmpty()) {
            return new ResponseTimeStats(0, 0, 0, 0, 0);
        }

        double avg = responseTimes.stream().mapToLong(Long::longValue).average().orElse(0);
        double median = responseTimes.get(responseTimes.size() / 2);
        int p90Index = Math.min((int) (responseTimes.size() * 0.9), responseTimes.size() - 1);
        double p90 = responseTimes.get(p90Index);

        return new ResponseTimeStats(avg, median, p90, responseTimes.get(0), responseTimes.get(responseTimes.size() - 1));
    }

    // Inner records for data transfer
    public record AnalyticsData(
            long totalConversations,
            long totalMessages,
            double averageResponseTime,
            double customerSatisfactionScore,
            double resolutionRate,
            double conversationsChange,
            double messagesChange,
            double responseTimeChange,
            double satisfactionChange,
            List<DailyStats> dailyStats,
            List<HourlyStats> hourlyStats,
            List<AgentPerformance> agentPerformance,
            Map<String, Long> conversationsByChannel,
            List<TopicStats> topTopics,
            ResponseTimeStats responseTimeStats
    ) {}

    public record DailyStats(String date, long conversations, long messages, long resolvedChats, double avgResponseTime) {}
    public record HourlyStats(int hour, long conversations, double avgWaitTime) {}
    public record AgentPerformance(Long agentId, String agentName, String avatarUrl, long handledChats, double avgResponseTime, double satisfactionScore, long totalMessages) {}
    public record TopicStats(String topic, long count, double percentage) {}
    public record ResponseTimeStats(double average, double median, double percentile90, double min, double max) {}
}
