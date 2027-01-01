package com.securetask.securetask.service;

import com.securetask.securetask.dto.task.TaskRequest;
import com.securetask.securetask.dto.task.TaskResponse;
import com.securetask.securetask.entity.Task;
import com.securetask.securetask.entity.User;
import com.securetask.securetask.metrics.TaskMetrics;
import com.securetask.securetask.repository.TaskRepository;
import com.securetask.securetask.repository.UserRepository;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import com.securetask.securetask.enums.TaskStatus;
import com.securetask.securetask.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;



@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final MeterRegistry meterRegistry;
    private final TaskMetrics taskMetrics;

    public TaskService(TaskRepository taskRepository,
                       UserRepository userRepository, MeterRegistry meterRegistry, TaskMetrics taskMetrics) {
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.meterRegistry = meterRegistry;
        this.taskMetrics = taskMetrics;
    }

    private User getUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));
    }

    private TaskResponse mapToResponse(Task task) {
        return new TaskResponse(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getStatus(),
                task.getDueDate(),
                task.getCreatedAt()
        );
    }

    //Reusable method
    private void updatePendingTasksGauge() {

        long pendingCount = taskRepository.countByStatus(
                TaskStatus.PENDING
        );

        taskMetrics.setPendingTasks(pendingCount);
    }

    // Create Task
    @Transactional
    public TaskResponse createTask(String email, TaskRequest request) {

        return meterRegistry.timer("securetask.tasks.creation.time")
                .record(() -> {

                    User user = getUser(email);

                    Task task = new Task();
                    task.setTitle(request.title());
                    task.setDescription(request.description());

                    if (request.status() != null) {
                        task.setStatus(request.status());
                    }

                    task.setDueDate(request.dueDate());
                    task.setUser(user);

                    // Save task
                    Task savedTask = taskRepository.save(task);

                    // Increment total tasks created counter
                    meterRegistry.counter("securetask.tasks.created").increment();

                    // Update pending tasks Gauge
                    updatePendingTasksGauge();
                    return mapToResponse(savedTask);
                });
    }

    // Get All Tasks
    @Transactional(readOnly = true)
    public Page<TaskResponse> getAllTasks(
            String email,
            int page,
            int size,
            String sortBy,
            String direction,
            TaskStatus status) {

        User user = getUser(email);

        Sort sort = direction.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<Task> tasks;

        if (status != null) {
            tasks = taskRepository.findByUserIdAndStatus(
                    user.getId(), status, pageable);
        } else {
            tasks = taskRepository.findByUserId(
                    user.getId(), pageable);
        }

        return tasks.map(this::mapToResponse);
    }

    // Get Task By ID
    @Transactional(readOnly = true)
    public TaskResponse getTaskById(String email, Long taskId) {

        User user = getUser(email);

        Task task = taskRepository
                .findByIdAndUserId(taskId, user.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Task not found"));

        return mapToResponse(task);
    }

    // Update Task
    @Transactional
    public TaskResponse updateTask(String email,
                                   Long taskId,
                                   TaskRequest request) {

        User user = getUser(email);

        Task task = taskRepository
                .findByIdAndUserId(taskId, user.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Task not found"));

        task.setTitle(request.title());
        task.setDescription(request.description());
        task.setDueDate(request.dueDate());

        if (request.status() != null) {
            task.setStatus(request.status());
        }

        // Save updated task
        Task updatedTask = taskRepository.save(task);

        // Refresh pending tasks Gauge
        updatePendingTasksGauge();

        return mapToResponse(updatedTask);
    }

    // Delete Task
    @Transactional
    public void deleteTask(String email, Long taskId) {

        User user = getUser(email);

        Task task = taskRepository
                .findByIdAndUserId(taskId, user.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Task not found"));

        taskRepository.delete(task);

        // Refresh pending tasks Gauge
        updatePendingTasksGauge();
    }
}