package com.todoapp.exception;

public class TodoNotFoundException extends RuntimeException {
    public TodoNotFoundException(Long id){
        super("Todo Not Found : " + id);
    }
}
