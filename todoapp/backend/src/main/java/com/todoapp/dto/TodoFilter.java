package com.todoapp.dto;

import com.todoapp.model.Priority;

import java.time.LocalDate;

/** Optional list filters; null means "don't filter on this". */
public record TodoFilter(Boolean completed, Priority priority, String category, String q, Boolean overdue,
                         LocalDate dueFrom, LocalDate dueTo) {
}
