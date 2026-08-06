package com.taskflow.backend.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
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
@JsonInclude(JsonInclude.Include.NON_NULL)
public class DashboardStatsResponse {
    private long totalTasks;
    private Map<String, Long> statusBreakdown;
    private Map<String, Long> priorityBreakdown;
    private long overdueCount;
    private long myTasksCount;
    private long unassignedCount;
    private Long totalUsers; // null for non-admins
    private List<TaskResponse> recentTasks;
    private List<TrendPoint> completedTrend;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TrendPoint {
        private String date;
        private long count;
    }
}
