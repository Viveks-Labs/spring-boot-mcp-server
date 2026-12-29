package com.vlabs.mcpserver.task;

import java.time.Instant;
import java.time.LocalDate;

/** What clients see. Keeps the JPA entity out of the MCP contract. */
public record TaskView(long id, String title, String description, TaskStatus status, TaskPriority priority,
        LocalDate dueDate, boolean overdue, Instant createdAt, Instant updatedAt) {

    static TaskView of(Task task, LocalDate today) {
        boolean overdue = task.getStatus() != TaskStatus.DONE && task.getDueDate() != null
                && task.getDueDate().isBefore(today);
        return new TaskView(task.getId(), task.getTitle(), task.getDescription(), task.getStatus(),
                task.getPriority(), task.getDueDate(), overdue, task.getCreatedAt(), task.getUpdatedAt());
    }

}
