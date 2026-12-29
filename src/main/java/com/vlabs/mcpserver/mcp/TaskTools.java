package com.vlabs.mcpserver.mcp;

import java.time.LocalDate;
import java.util.List;

import com.vlabs.mcpserver.task.TaskPriority;
import com.vlabs.mcpserver.task.TaskService;
import com.vlabs.mcpserver.task.TaskStatus;
import com.vlabs.mcpserver.task.TaskSummary;
import com.vlabs.mcpserver.task.TaskUpdate;
import com.vlabs.mcpserver.task.TaskView;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

/**
 * The task tools that Claude can call.
 *
 * <p>Each method marked {@code @McpTool} becomes one tool. Spring AI reads the method's parameters to
 * tell Claude which inputs it needs. If a method throws an exception, its message goes back to Claude,
 * which can correct the input and try again.
 *
 * <p>In the annotations:
 * <ul>
 * <li>description: how Claude decides when to use the tool</li>
 * <li>required = false: Claude may leave this input out, and the method then receives null</li>
 * <li>readOnlyHint / destructiveHint: tells the client whether the tool only reads, or can change or
 * remove data, so it can ask you first</li>
 * </ul>
 *
 * <p>Every call is recorded in the log by {@link ToolLog}.
 *
 * <p>To add a tool, add a method like these and restart the app.
 */
@Component
public class TaskTools {

    private final TaskService tasks;
    private final ToolLog toolLog;

    /** Spring passes in both objects automatically. */
    public TaskTools(TaskService tasks, ToolLog toolLog) {
        this.tasks = tasks;
        this.toolLog = toolLog;
    }

    @McpTool(name = "create_task", title = "Create task",
            description = "Create a task. New tasks start with status TODO.",
            annotations = @McpTool.McpAnnotations(destructiveHint = false, openWorldHint = false))
    public TaskView createTask(
            @McpToolParam(description = "Short title, at most 200 characters") String title,
            @McpToolParam(description = "Longer details", required = false) String description,
            @McpToolParam(description = "Priority; defaults to MEDIUM", required = false) TaskPriority priority,
            @McpToolParam(description = "Due date as YYYY-MM-DD", required = false) LocalDate dueDate) {
        // toolLog.run does the work in the lambda (after "->") and writes a log line about it.
        return toolLog.run("create_task", "title=" + title + ", priority=" + priority + ", dueDate=" + dueDate,
                () -> tasks.create(title, description, priority, dueDate));
    }

    @McpTool(name = "list_tasks", title = "List tasks",
            description = "List tasks, soonest due date first. Optionally filter by status and priority.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false,
                    idempotentHint = true, openWorldHint = false))
    public List<TaskView> listTasks(
            @McpToolParam(description = "Only tasks with this status", required = false) TaskStatus status,
            @McpToolParam(description = "Only tasks with this priority", required = false) TaskPriority priority,
            @McpToolParam(description = "Maximum results, 1-200; defaults to 50", required = false) Integer limit) {
        return toolLog.run("list_tasks", "status=" + status + ", priority=" + priority + ", limit=" + limit,
                () -> tasks.list(status, priority, limit));
    }

    @McpTool(name = "get_task", title = "Get task", description = "Get one task by id.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false,
                    idempotentHint = true, openWorldHint = false))
    public TaskView getTask(@McpToolParam(description = "Task id") long id) {
        return toolLog.run("get_task", "id=" + id, () -> tasks.get(id));
    }

    @McpTool(name = "update_task", title = "Update task",
            description = "Update a task. Only the fields you pass change. To complete a task, set status to DONE.",
            annotations = @McpTool.McpAnnotations(destructiveHint = true, idempotentHint = true,
                    openWorldHint = false))
    public TaskView updateTask(
            @McpToolParam(description = "Task id") long id,
            @McpToolParam(description = "New title", required = false) String title,
            @McpToolParam(description = "New description", required = false) String description,
            @McpToolParam(description = "New status", required = false) TaskStatus status,
            @McpToolParam(description = "New priority", required = false) TaskPriority priority,
            @McpToolParam(description = "New due date as YYYY-MM-DD", required = false) LocalDate dueDate,
            @McpToolParam(description = "Set true to remove the due date", required = false) Boolean clearDueDate) {
        TaskUpdate update = new TaskUpdate(title, description, status, priority, dueDate,
                Boolean.TRUE.equals(clearDueDate));
        return toolLog.run("update_task", "id=" + id + ", status=" + status + ", priority=" + priority
                + ", dueDate=" + dueDate, () -> tasks.update(id, update));
    }

    @McpTool(name = "delete_task", title = "Delete task",
            description = "Permanently delete a task. This cannot be undone.",
            annotations = @McpTool.McpAnnotations(destructiveHint = true, idempotentHint = true,
                    openWorldHint = false))
    public String deleteTask(@McpToolParam(description = "Task id") long id) {
        return toolLog.run("delete_task", "id=" + id, () -> {
            tasks.delete(id);
            return "Deleted task " + id;
        });
    }

    @McpTool(name = "summarize_tasks", title = "Summarize tasks",
            description = "Count tasks by status, plus how many are overdue.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false,
                    idempotentHint = true, openWorldHint = false))
    public TaskSummary summarizeTasks() {
        return toolLog.run("summarize_tasks", "", tasks::summary);
    }

}
