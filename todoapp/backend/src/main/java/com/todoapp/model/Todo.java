package com.todoapp.model;

public record Todo(Long id, String title, String description, boolean completed) {
}
