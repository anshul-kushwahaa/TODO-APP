package com.todoapp.controller;

import com.todoapp.dto.TodoRequest;
import com.todoapp.model.Todo;
import com.todoapp.service.TodoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/todos")
public class TodoController {

    private final TodoService service;

    public TodoController(TodoService service) {
        this.service = service;
    }

    @GetMapping
    public List<Todo> list() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public Todo get(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    public ResponseEntity<Todo> create(@RequestBody TodoRequest request) {
        boolean completed = Boolean.TRUE.equals(request.completed());
        Todo saved = service.create(request.title(), request.description(), completed);
        return ResponseEntity
                .created(URI.create("/api/todos/" + saved.id()))
                .body(saved);
    }

    @PutMapping("/{id}")
    public Todo update(@PathVariable Long id, @RequestBody TodoRequest request) {
        boolean completed = Boolean.TRUE.equals(request.completed());
        return service.update(id, request.title(), request.description(), completed);
    }

    @PatchMapping("/{id}")
    public Todo patch(@PathVariable Long id, @RequestBody TodoRequest request) {
        return service.patch(id, request.title(), request.description(), request.completed());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}