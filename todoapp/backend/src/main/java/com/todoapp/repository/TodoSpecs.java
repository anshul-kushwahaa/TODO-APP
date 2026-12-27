package com.todoapp.repository;

import com.todoapp.model.Priority;
import com.todoapp.model.Todo;
import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.Predicate;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Composable query fragments used for filtering, searching and stats. */
public final class TodoSpecs {

    private TodoSpecs() {
    }

    public static Specification<Todo> ownedBy(Long ownerId) {
        return (root, query, cb) -> cb.equal(root.get("owner").get("id"), ownerId);
    }

    public static Specification<Todo> completed(boolean completed) {
        return (root, query, cb) -> cb.equal(root.get("completed"), completed);
    }

    public static Specification<Todo> priority(Priority priority) {
        return (root, query, cb) -> cb.equal(root.get("priority"), priority);
    }

    public static Specification<Todo> category(String category) {
        return (root, query, cb) -> cb.equal(cb.lower(root.get("category")), category.toLowerCase());
    }

    public static Specification<Todo> search(String text) {
        String pattern = "%" + text.toLowerCase().replace("%", "\\%").replace("_", "\\_") + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("title")), pattern, '\\'),
                cb.like(cb.lower(cb.coalesce(root.<String>get("description"), "")), pattern, '\\'));
    }

    /** Open todos whose due date is before the given day. */
    public static Specification<Todo> overdue(LocalDate today) {
        return (root, query, cb) -> cb.and(
                cb.isFalse(root.get("completed")),
                cb.isNotNull(root.get("dueDate")),
                cb.lessThan(root.<LocalDate>get("dueDate"), today));
    }

    public static Specification<Todo> dueOn(LocalDate day) {
        return (root, query, cb) -> cb.equal(root.get("dueDate"), day);
    }

    /** Due date within [from, to]; either bound may be null. */
    public static Specification<Todo> dueBetween(LocalDate from, LocalDate to) {
        return (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            ps.add(cb.isNotNull(root.get("dueDate")));
            if (from != null) ps.add(cb.greaterThanOrEqualTo(root.<LocalDate>get("dueDate"), from));
            if (to != null) ps.add(cb.lessThanOrEqualTo(root.<LocalDate>get("dueDate"), to));
            return cb.and(ps.toArray(new Predicate[0]));
        };
    }

    public static Specification<Todo> completedSince(Instant since) {
        return (root, query, cb) -> cb.and(
                cb.isNotNull(root.get("completedAt")),
                cb.greaterThanOrEqualTo(root.<Instant>get("completedAt"), since));
    }

    public static Specification<Todo> createdSince(Instant since) {
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.<Instant>get("createdAt"), since);
    }
}
