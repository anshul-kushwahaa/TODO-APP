package com.todoapp.dto;

import com.todoapp.model.Priority;
import com.todoapp.model.Todo;

import java.time.Instant;
import java.time.LocalDate;

public record TodoResponse(
        Long id,
        String title,
        String description,
        boolean completed,
        Priority priority,
        LocalDate dueDate,
        String category,
        boolean overdue,
        Instant createdAt,
        Instant updatedAt,
        Instant completedAt) {

    public static TodoResponse from(Todo t, LocalDate today) {
        boolean overdue = !t.isCompleted() && t.getDueDate() != null && t.getDueDate().isBefore(today);
        return new TodoResponse(t.getId(), t.getTitle(), t.getDescription(), t.isCompleted(), t.getPriority(),
                t.getDueDate(), t.getCategory(), overdue, t.getCreatedAt(), t.getUpdatedAt(), t.getCompletedAt());
    }
}
