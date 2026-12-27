package com.todoapp.dto;

import com.todoapp.model.Priority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Full representation used by create (POST) and replace (PUT). */
public record TodoRequest(
        @NotBlank(message = "Title is required") @Size(max = 200, message = "Title must be at most 200 characters") String title,
        @Size(max = 2000, message = "Description must be at most 2000 characters") String description,
        Boolean completed,
        Priority priority,
        LocalDate dueDate,
        @Size(max = 50, message = "Category must be at most 50 characters") String category) {
}
