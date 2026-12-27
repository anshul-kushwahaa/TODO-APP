package com.todoapp.dto;

public record StatsResponse(
        long total,
        long completed,
        long open,
        long overdue,
        long dueToday,
        long upcoming,
        long highPriorityOpen,
        long mediumPriorityOpen,
        long lowPriorityOpen,
        int completionRate) {
}
