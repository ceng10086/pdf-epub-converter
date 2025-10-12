package com.example.converter.service.job;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ConversionJobView(
        UUID id,
        ConversionStatus status,
        Instant createdAt,
        Instant startedAt,
        Instant finishedAt,
        String error,
        double progress,
        int totalTasks,
        int completedTasks,
        List<String> logs,
        List<String> outputs,
        List<ConversionTaskView> tasks
) {
}
