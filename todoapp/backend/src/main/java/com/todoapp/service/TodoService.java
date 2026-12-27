package com.todoapp.service;

import com.todoapp.dto.DayActivity;
import com.todoapp.dto.PageResponse;
import com.todoapp.dto.StatsResponse;
import com.todoapp.dto.TodoFilter;
import com.todoapp.dto.TodoPatchRequest;
import com.todoapp.dto.TodoRequest;
import com.todoapp.dto.TodoResponse;
import com.todoapp.exception.TodoNotFoundException;
import com.todoapp.model.Priority;
import com.todoapp.model.Todo;
import com.todoapp.repository.TodoRepository;
import com.todoapp.repository.TodoSpecs;
import com.todoapp.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

@Service
@Transactional
public class TodoService {

    private static final Set<String> SORTABLE = Set.of("createdAt", "dueDate", "title", "updatedAt");
    private static final int MAX_PAGE_SIZE = 100;

    private final TodoRepository todos;
    private final UserRepository users;

    public TodoService(TodoRepository todos, UserRepository users) {
        this.todos = todos;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public PageResponse<TodoResponse> list(Long userId, TodoFilter f, int page, int size, String sortBy, String dir) {
        Specification<Todo> spec = TodoSpecs.ownedBy(userId);
        LocalDate today = LocalDate.now();
        if (f.completed() != null) spec = spec.and(TodoSpecs.completed(f.completed()));
        if (f.priority() != null) spec = spec.and(TodoSpecs.priority(f.priority()));
        if (hasText(f.category())) spec = spec.and(TodoSpecs.category(f.category().trim()));
        if (hasText(f.q())) spec = spec.and(TodoSpecs.search(f.q().trim()));
        if (Boolean.TRUE.equals(f.overdue())) spec = spec.and(TodoSpecs.overdue(today));
        if (f.dueFrom() != null || f.dueTo() != null) spec = spec.and(TodoSpecs.dueBetween(f.dueFrom(), f.dueTo()));

        String field = SORTABLE.contains(sortBy) ? sortBy : "createdAt";
        Sort.Direction direction = "asc".equalsIgnoreCase(dir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Sort sort = Sort.by(direction, field).and(Sort.by(Sort.Direction.DESC, "id"));
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE), sort);

        return PageResponse.from(todos.findAll(spec, pageable), t -> TodoResponse.from(t, today));
    }

    @Transactional(readOnly = true)
    public TodoResponse get(Long userId, Long id) {
        return TodoResponse.from(find(userId, id), LocalDate.now());
    }

    public TodoResponse create(Long userId, TodoRequest req) {
        Todo todo = new Todo(users.getReferenceById(userId));
        apply(todo, req);
        return TodoResponse.from(todos.save(todo), LocalDate.now());
    }

    public TodoResponse replace(Long userId, Long id, TodoRequest req) {
        Todo todo = find(userId, id);
        apply(todo, req);
        return TodoResponse.from(todos.save(todo), LocalDate.now());
    }

    public TodoResponse patch(Long userId, Long id, TodoPatchRequest req) {
        Todo todo = find(userId, id);
        if (req.title() != null) {
            if (req.title().isBlank()) throw new IllegalArgumentException("Title must not be blank");
            todo.setTitle(req.title().trim());
        }
        if (req.description() != null) todo.setDescription(blankToNull(req.description()));
        if (req.completed() != null) todo.setCompleted(req.completed());
        if (req.priority() != null) todo.setPriority(req.priority());
        if (req.dueDate() != null) todo.setDueDate(req.dueDate());
        if (req.category() != null) todo.setCategory(blankToNull(req.category()));
        return TodoResponse.from(todos.save(todo), LocalDate.now());
    }

    public void delete(Long userId, Long id) {
        todos.delete(find(userId, id));
    }

    @Transactional(readOnly = true)
    public List<String> categories(Long userId) {
        return todos.findCategories(userId);
    }

    @Transactional(readOnly = true)
    public StatsResponse stats(Long userId) {
        LocalDate today = LocalDate.now();
        Specification<Todo> mine = TodoSpecs.ownedBy(userId);
        Specification<Todo> open = mine.and(TodoSpecs.completed(false));
        long total = todos.count(mine);
        long completed = todos.count(mine.and(TodoSpecs.completed(true)));
        long overdue = todos.count(mine.and(TodoSpecs.overdue(today)));
        long dueToday = todos.count(open.and(TodoSpecs.dueOn(today)));
        long upcoming = todos.count(open.and(TodoSpecs.dueBetween(today.plusDays(1), today.plusDays(7))));
        long high = todos.count(open.and(TodoSpecs.priority(Priority.HIGH)));
        long medium = todos.count(open.and(TodoSpecs.priority(Priority.MEDIUM)));
        long low = todos.count(open.and(TodoSpecs.priority(Priority.LOW)));
        int rate = total == 0 ? 0 : (int) Math.round(completed * 100.0 / total);
        return new StatsResponse(total, completed, total - completed, overdue, dueToday, upcoming,
                high, medium, low, rate);
    }

    /** Created/completed counts for each of the last {@code days} days (oldest first, zero-filled). */
    @Transactional(readOnly = true)
    public List<DayActivity> activity(Long userId, int days) {
        int n = Math.min(Math.max(days, 1), 90);
        ZoneId zone = ZoneId.systemDefault();
        LocalDate today = LocalDate.now(zone);
        LocalDate first = today.minusDays(n - 1L);
        Instant since = first.atStartOfDay(zone).toInstant();

        Map<LocalDate, long[]> counts = new TreeMap<>();
        for (int i = 0; i < n; i++) counts.put(first.plusDays(i), new long[2]);

        Specification<Todo> mine = TodoSpecs.ownedBy(userId);
        for (Todo t : todos.findAll(mine.and(TodoSpecs.createdSince(since)))) {
            long[] c = counts.get(t.getCreatedAt().atZone(zone).toLocalDate());
            if (c != null) c[0]++;
        }
        for (Todo t : todos.findAll(mine.and(TodoSpecs.completedSince(since)))) {
            long[] c = counts.get(t.getCompletedAt().atZone(zone).toLocalDate());
            if (c != null) c[1]++;
        }
        return counts.entrySet().stream()
                .map(e -> new DayActivity(e.getKey(), e.getValue()[0], e.getValue()[1])).toList();
    }

    /** Deletes all completed todos of the user; returns how many were removed. */
    public int clearCompleted(Long userId) {
        return todos.deleteCompleted(userId);
    }

    /** Looks up by id AND owner, so other users' todos look like they don't exist. */
    private Todo find(Long userId, Long id) {
        return todos.findByIdAndOwnerId(id, userId).orElseThrow(() -> new TodoNotFoundException(id));
    }

    private void apply(Todo todo, TodoRequest req) {
        todo.setTitle(req.title().trim());
        todo.setDescription(blankToNull(req.description()));
        todo.setCompleted(Boolean.TRUE.equals(req.completed()));
        todo.setPriority(req.priority() != null ? req.priority() : Priority.MEDIUM);
        todo.setDueDate(req.dueDate());
        todo.setCategory(blankToNull(req.category()));
    }

    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
