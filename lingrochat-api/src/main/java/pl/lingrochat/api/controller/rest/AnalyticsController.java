package pl.lingrochat.api.controller.rest;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import pl.lingrochat.api.dto.response.AnalyticsResponse;
import pl.lingrochat.api.dto.response.QueueStatsResponse;
import pl.lingrochat.core.port.ChatQueueStore;
import pl.lingrochat.core.port.PresenceStore;
import pl.lingrochat.core.service.AnalyticsService;
import pl.lingrochat.security.principal.UserPrincipal;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final ChatQueueStore chatQueueStore;
    private final PresenceStore presenceStore;

    @GetMapping
    public ResponseEntity<AnalyticsResponse> getAnalytics(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "30") int days) {

        if (days < 1 || days > 365) {
            days = 30;
        }

        AnalyticsService.AnalyticsData data = analyticsService.getAnalytics(principal.getOrganizationId(), days);

        return ResponseEntity.ok(mapToResponse(data));
    }

    /**
     * Statystyki kolejki w czasie rzeczywistym z Redis.
     * Szybkie odpytanie bez obciążania bazy danych.
     */
    @GetMapping("/queue")
    public ResponseEntity<QueueStatsResponse> getQueueStats(
            @AuthenticationPrincipal UserPrincipal principal) {

        Long orgId = principal.getOrganizationId();

        return ResponseEntity.ok(QueueStatsResponse.builder()
                .waitingCount(chatQueueStore.getWaitingCount(orgId))
                .averageWaitTimeSeconds(chatQueueStore.getAverageWaitTimeSeconds(orgId))
                .onlineAgentsCount(presenceStore.getOnlineAgentCount(orgId))
                .onlineCustomersCount(presenceStore.getOnlineCustomerCount(orgId))
                .build());
    }

    private AnalyticsResponse mapToResponse(AnalyticsService.AnalyticsData data) {
        return AnalyticsResponse.builder()
                .totalConversations(data.totalConversations())
                .totalMessages(data.totalMessages())
                .averageResponseTime(data.averageResponseTime())
                .customerSatisfactionScore(data.customerSatisfactionScore())
                .resolutionRate(data.resolutionRate())
                .conversationsChange(data.conversationsChange())
                .messagesChange(data.messagesChange())
                .responseTimeChange(data.responseTimeChange())
                .satisfactionChange(data.satisfactionChange())
                .dailyStats(data.dailyStats().stream()
                        .map(d -> AnalyticsResponse.DailyStats.builder()
                                .date(d.date())
                                .conversations(d.conversations())
                                .messages(d.messages())
                                .resolvedChats(d.resolvedChats())
                                .avgResponseTime(d.avgResponseTime())
                                .build())
                        .toList())
                .hourlyStats(data.hourlyStats().stream()
                        .map(h -> AnalyticsResponse.HourlyStats.builder()
                                .hour(h.hour())
                                .conversations(h.conversations())
                                .avgWaitTime(h.avgWaitTime())
                                .build())
                        .toList())
                .agentPerformance(data.agentPerformance().stream()
                        .map(a -> AnalyticsResponse.AgentPerformance.builder()
                                .agentId(a.agentId())
                                .agentName(a.agentName())
                                .avatarUrl(a.avatarUrl())
                                .handledChats(a.handledChats())
                                .avgResponseTime(a.avgResponseTime())
                                .satisfactionScore(a.satisfactionScore())
                                .totalMessages(a.totalMessages())
                                .build())
                        .toList())
                .conversationsByChannel(data.conversationsByChannel())
                .topTopics(data.topTopics().stream()
                        .map(t -> AnalyticsResponse.TopicStats.builder()
                                .topic(t.topic())
                                .count(t.count())
                                .percentage(t.percentage())
                                .build())
                        .toList())
                .responseTimeStats(AnalyticsResponse.ResponseTimeStats.builder()
                        .average(data.responseTimeStats().average())
                        .median(data.responseTimeStats().median())
                        .percentile90(data.responseTimeStats().percentile90())
                        .min(data.responseTimeStats().min())
                        .max(data.responseTimeStats().max())
                        .build())
                .build();
    }
}
