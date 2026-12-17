package com.todoapp.dto;

public record TodoRequest(String title, String description, boolean completed) {
    
}
