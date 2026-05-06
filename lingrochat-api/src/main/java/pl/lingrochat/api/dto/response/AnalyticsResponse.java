package pl.lingrochat.api.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalyticsResponse {

    private long totalConversations;
    private long totalMessages;
    private double averageResponseTime;
    private double customerSatisfactionScore;
    private double resolutionRate;
    private double conversationsChange;
    private double messagesChange;
    private double responseTimeChange;
    private double satisfactionChange;
    private List<DailyStats> dailyStats;
    private List<HourlyStats> hourlyStats;
    private List<AgentPerformance> agentPerformance;
    private Map<String, Long> conversationsByChannel;
    private List<TopicStats> topTopics;
    private ResponseTimeStats responseTimeStats;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DailyStats {
        private String date;
        private long conversations;
        private long messages;
        private long resolvedChats;
        private double avgResponseTime;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HourlyStats {
        private int hour;
        private long conversations;
        private double avgWaitTime;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AgentPerformance {
        private Long agentId;
        private String agentName;
        private String avatarUrl;
        private long handledChats;
        private double avgResponseTime;
        private double satisfactionScore;
        private long totalMessages;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TopicStats {
        private String topic;
        private long count;
        private double percentage;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ResponseTimeStats {
        private double average;
        private double median;
        private double percentile90;
        private double min;
        private double max;
    }
}
