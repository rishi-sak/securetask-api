package com.securetask.securetask.repository;

import com.securetask.securetask.entity.Task;
import com.securetask.securetask.enums.TaskStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TaskRepository extends JpaRepository<Task, Long> {

    Page<Task> findByUserId(Long userId, Pageable pageable);

    Optional<Task> findByIdAndUserId(Long taskId, Long userId);

    Page<Task> findByUserIdAndStatus(
            Long userId,
            TaskStatus status,
            Pageable pageable
    );

    long countByStatusAndUserId(TaskStatus status, Long userId);

    long countByStatus(TaskStatus status);
}