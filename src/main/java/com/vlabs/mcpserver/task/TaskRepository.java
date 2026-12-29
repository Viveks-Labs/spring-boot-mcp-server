package com.vlabs.mcpserver.task;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Database access for tasks. This is only an interface: Spring Data writes the code at startup.
 * JpaRepository already provides save, findById, delete and count. For the other methods, Spring Data
 * works out the query from the method name, or uses the one given in {@code @Query}.
 */
public interface TaskRepository extends JpaRepository<Task, Long> {

    /** Soonest due first, undated tasks last. A null filter matches everything. */
    @Query("""
            select t from Task t
            where (:status is null or t.status = :status)
              and (:priority is null or t.priority = :priority)
            order by t.dueDate asc nulls last, t.id asc
            """)
    List<Task> search(@Param("status") TaskStatus status, @Param("priority") TaskPriority priority,
            Pageable pageable);

    long countByStatus(TaskStatus status);

    long countByDueDateBeforeAndStatusNot(LocalDate date, TaskStatus status);

    List<Task> findByStatusNotOrderByIdAsc(TaskStatus status);

}
