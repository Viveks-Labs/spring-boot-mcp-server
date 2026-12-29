package com.vlabs.mcpserver.task;

import java.time.LocalDate;

/** A partial update: null fields are left as they are. */
public record TaskUpdate(String title, String description, TaskStatus status, TaskPriority priority,
        LocalDate dueDate, boolean clearDueDate) {
}
