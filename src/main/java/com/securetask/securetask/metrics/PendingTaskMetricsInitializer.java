package com.securetask.securetask.metrics;

import com.securetask.securetask.enums.TaskStatus;
import com.securetask.securetask.repository.TaskRepository;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class PendingTaskMetricsInitializer {

    private final TaskRepository taskRepository;
    private final TaskMetrics taskMetrics;

    public PendingTaskMetricsInitializer(
            TaskRepository taskRepository,
            TaskMetrics taskMetrics) {

        this.taskRepository = taskRepository;
        this.taskMetrics = taskMetrics;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void initializePendingTaskGauge() {

        long pendingCount =
                taskRepository.countByStatus(TaskStatus.PENDING);

        taskMetrics.setPendingTasks(pendingCount);
    }
}
