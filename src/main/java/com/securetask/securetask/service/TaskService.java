package com.securetask.securetask.service;

import com.securetask.securetask.dto.task.TaskRequest;
import com.securetask.securetask.dto.task.TaskResponse;
import com.securetask.securetask.entity.Task;
import com.securetask.securetask.entity.User;
import com.securetask.securetask.repository.TaskRepository;
import com.securetask.securetask.repository.UserRepository;

import com.securetask.securetask.exception.ResourceNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;

    public TaskService(TaskRepository taskRepository,
                       UserRepository userRepository) {
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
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

    // Create Task
    @Transactional
    public TaskResponse createTask(String email, TaskRequest request) {

        User user = getUser(email);

        Task task = new Task();
        task.setTitle(request.title());
        task.setDescription(request.description());

        if (request.status() != null) {
            task.setStatus(request.status());
        }

        task.setDueDate(request.dueDate());
        task.setUser(user);

        return mapToResponse(taskRepository.save(task));
    }

    // Get All Tasks
    @Transactional(readOnly = true)
    public List<TaskResponse> getAllTasks(String email) {

        User user = getUser(email);

        return taskRepository.findByUserId(user.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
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

        return mapToResponse(taskRepository.save(task));
    }

    // Delete Task
    @Transactional
    public void deleteTask(String email, Long taskId) {

        User user = getUser(email);

        Task task = taskRepository
                .findByIdAndUserId(taskId, user.getId())
                .orElseThrow(() ->
                        new RuntimeException("Task not found"));

        taskRepository.delete(task);
    }
}