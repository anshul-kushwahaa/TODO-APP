package com.todoapp.service;

import com.todoapp.exception.TodoNotFoundException;
import com.todoapp.model.Todo;
import org.springframework.stereotype.Service;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.List;
import java.util.ArrayList;

@Service
public class TodoService {
    private final Map<Long, Todo> store = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);

    public TodoService(){
        create("Learn Java Spring", "Day 2", false);
    }

    public List<Todo> findAll() {
        return new ArrayList<>(store.values());
    }
    public Todo findById(Long id){
        Todo todo = store.get(id);
        if(todo == null){
            throw new TodoNotFoundException(id);
        }
        return todo;
    }
    public Todo create(String title, String description, boolean completed){
        Long id = nextId.getAndIncrement();
        Todo todo = new Todo(id, title, description, completed);
        store.put(id, todo);
        return todo;
    }

    public Todo update(Long id, String title, String description, boolean completed){
        findById(id);
        Todo updated = new Todo(id, title, description, completed);
        store.put(id, updated);
        return updated;
    }
    public void delete(Long id){
        if(store.remove(id) == null) {
            throw new TodoNotFoundException(id);
        }
    }

    public Todo patch(Long id, String title, String description, boolean completed){
        Todo old = findById(id);
        Todo updated = new Todo(id, title != null ? title : old.title(), description != null ? description : old.description(), completed);
        store.put(id, updated);
        return updated;
    }
}
