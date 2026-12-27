package com.todoapp.controller;

import com.todoapp.dto.DayActivity;
import com.todoapp.dto.PageResponse;
import com.todoapp.dto.StatsResponse;
import com.todoapp.dto.TodoFilter;
import com.todoapp.dto.TodoPatchRequest;
import com.todoapp.dto.TodoRequest;
import com.todoapp.dto.TodoResponse;
import com.todoapp.model.Priority;
import com.todoapp.service.TodoService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/todos")
public class TodoController {

    private final TodoService service;

    public TodoController(TodoService service) {
        this.service = service;
    }

    private static Long userId(Jwt jwt) {
        return jwt.<Number>getClaim("uid").longValue();
    }

    @GetMapping
    public PageResponse<TodoResponse> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) Boolean completed,
            @RequestParam(required = false) Priority priority,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Boolean overdue,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueTo,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String dir) {
        return service.list(userId(jwt), new TodoFilter(completed, priority, category, q, overdue, dueFrom, dueTo),
                page, size, sortBy, dir);
    }

    @GetMapping("/stats")
    public StatsResponse stats(@AuthenticationPrincipal Jwt jwt) {
        return service.stats(userId(jwt));
    }

    @GetMapping("/activity")
    public List<DayActivity> activity(@AuthenticationPrincipal Jwt jwt,
                                      @RequestParam(defaultValue = "7") int days) {
        return service.activity(userId(jwt), days);
    }

    @DeleteMapping("/completed")
    public Map<String, Integer> clearCompleted(@AuthenticationPrincipal Jwt jwt) {
        return Map.of("deleted", service.clearCompleted(userId(jwt)));
    }

    @GetMapping("/categories")
    public List<String> categories(@AuthenticationPrincipal Jwt jwt) {
        return service.categories(userId(jwt));
    }

    @GetMapping("/{id}")
    public TodoResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.get(userId(jwt), id);
    }

    @PostMapping
    public ResponseEntity<TodoResponse> create(@AuthenticationPrincipal Jwt jwt,
                                               @Valid @RequestBody TodoRequest request) {
        TodoResponse saved = service.create(userId(jwt), request);
        return ResponseEntity.created(URI.create("/api/todos/" + saved.id())).body(saved);
    }

    @PutMapping("/{id}")
    public TodoResponse replace(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                @Valid @RequestBody TodoRequest request) {
        return service.replace(userId(jwt), id, request);
    }

    @PatchMapping("/{id}")
    public TodoResponse patch(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                              @Valid @RequestBody TodoPatchRequest request) {
        return service.patch(userId(jwt), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        service.delete(userId(jwt), id);
    }
}
