package com.todoapp.repository;

import com.todoapp.model.Todo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TodoRepository extends JpaRepository<Todo, Long>, JpaSpecificationExecutor<Todo> {

    Optional<Todo> findByIdAndOwnerId(Long id, Long ownerId);

    @Query("select distinct t.category from Todo t "
            + "where t.owner.id = :ownerId and t.category is not null order by t.category")
    List<String> findCategories(@Param("ownerId") Long ownerId);

    @Modifying(clearAutomatically = true)
    @Query("delete from Todo t where t.owner.id = :ownerId and t.completed = true")
    int deleteCompleted(@Param("ownerId") Long ownerId);
}
