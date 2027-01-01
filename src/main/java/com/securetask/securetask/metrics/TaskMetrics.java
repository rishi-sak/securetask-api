package com.securetask.securetask.metrics;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicLong;

@Component
public class TaskMetrics {

    private final AtomicLong pendingTasks = new AtomicLong(0);

    public TaskMetrics(MeterRegistry meterRegistry) {

        Gauge.builder(
                "securetask.tasks.pending",
                pendingTasks,
                AtomicLong::get
        ).register(meterRegistry);
    }

    public void setPendingTasks(long count) {
        pendingTasks.set(count);
    }
}