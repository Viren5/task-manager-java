package com.taskflow.backend.service;

import com.taskflow.backend.dto.response.DashboardStatsResponse;
import com.taskflow.backend.dto.response.TaskResponse;
import com.taskflow.backend.model.Role;
import com.taskflow.backend.model.Task;
import com.taskflow.backend.model.TaskPriority;
import com.taskflow.backend.model.TaskStatus;
import com.taskflow.backend.model.User;
import com.taskflow.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final MongoTemplate mongoTemplate;
    private final UserRepository userRepository;
    private final TaskConverter taskConverter;

    public DashboardStatsResponse getStats(User currentUser) {
        Criteria scope = currentUser.getRole() == Role.ADMIN
                ? new Criteria()
                : new Criteria().orOperator(
                        Criteria.where("createdById").is(currentUser.getId()),
                        Criteria.where("assignedToId").is(currentUser.getId()));

        long totalTasks = count(scope);

        Map<String, Long> statusBreakdown = new LinkedHashMap<>();
        for (TaskStatus s : TaskStatus.values()) {
            statusBreakdown.put(s.getValue(), count(andCriteria(scope, Criteria.where("status").is(s))));
        }

        Map<String, Long> priorityBreakdown = new LinkedHashMap<>();
        for (TaskPriority p : TaskPriority.values()) {
            priorityBreakdown.put(p.getValue(), count(andCriteria(scope, Criteria.where("priority").is(p))));
        }

        long overdueCount = count(andCriteria(scope,
                Criteria.where("dueDate").lt(Instant.now()).and("status").ne(TaskStatus.DONE)));

        long myTasksCount = count(Criteria.where("assignedToId").is(currentUser.getId()));

        long unassignedCount = count(andCriteria(scope, Criteria.where("assignedToId").isNull()));

        Long totalUsers = currentUser.getRole() == Role.ADMIN ? userRepository.count() : null;

        Query recentQuery = new Query(scope).with(Sort.by(Sort.Direction.DESC, "createdAt")).limit(5);
        List<Task> recentTasks = mongoTemplate.find(recentQuery, Task.class);
        List<TaskResponse> recentTaskResponses = taskConverter.toResponses(recentTasks);

        List<DashboardStatsResponse.TrendPoint> completedTrend = buildCompletedTrend(scope);

        return DashboardStatsResponse.builder()
                .totalTasks(totalTasks)
                .statusBreakdown(statusBreakdown)
                .priorityBreakdown(priorityBreakdown)
                .overdueCount(overdueCount)
                .myTasksCount(myTasksCount)
                .unassignedCount(unassignedCount)
                .totalUsers(totalUsers)
                .recentTasks(recentTaskResponses)
                .completedTrend(completedTrend)
                .build();
    }

    private List<DashboardStatsResponse.TrendPoint> buildCompletedTrend(Criteria scope) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        LocalDate sevenDaysAgo = today.minusDays(6);
        Instant fromInstant = sevenDaysAgo.atStartOfDay(ZoneOffset.UTC).toInstant();

        Criteria doneCriteria = andCriteria(scope,
                Criteria.where("status").is(TaskStatus.DONE).and("completedAt").gte(fromInstant));

        Query doneQuery = new Query(doneCriteria);
        List<Task> doneTasks = mongoTemplate.find(doneQuery, Task.class);

        DateTimeFormatter fmt = DateTimeFormatter.ISO_LOCAL_DATE;
        Map<String, Long> counts = new LinkedHashMap<>();
        for (Task t : doneTasks) {
            if (t.getCompletedAt() == null) continue;
            String key = LocalDate.ofInstant(t.getCompletedAt(), ZoneOffset.UTC).format(fmt);
            counts.merge(key, 1L, Long::sum);
        }

        List<DashboardStatsResponse.TrendPoint> trend = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate day = sevenDaysAgo.plusDays(i);
            String key = day.format(fmt);
            trend.add(DashboardStatsResponse.TrendPoint.builder()
                    .date(key)
                    .count(counts.getOrDefault(key, 0L))
                    .build());
        }
        return trend;
    }

    private long count(Criteria criteria) {
        return mongoTemplate.count(new Query(criteria), Task.class);
    }

    private Criteria andCriteria(Criteria base, Criteria extra) {
        // Combine an (already possibly empty) scope criteria with an extra condition
        if (isEmpty(base)) return extra;
        return new Criteria().andOperator(base, extra);
    }

    private boolean isEmpty(Criteria criteria) {
        return criteria.getCriteriaObject().keySet().isEmpty();
    }
}
