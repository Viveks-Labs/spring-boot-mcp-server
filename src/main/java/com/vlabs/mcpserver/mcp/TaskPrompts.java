package com.vlabs.mcpserver.mcp;

import java.util.List;

import com.vlabs.mcpserver.task.TaskService;
import com.vlabs.mcpserver.task.TaskView;
import io.modelcontextprotocol.spec.McpSchema.PromptMessage;
import io.modelcontextprotocol.spec.McpSchema.Role;
import io.modelcontextprotocol.spec.McpSchema.TextContent;

import org.springframework.ai.mcp.annotation.McpArg;
import org.springframework.ai.mcp.annotation.McpComplete;
import org.springframework.ai.mcp.annotation.McpPrompt;
import org.springframework.stereotype.Component;

/**
 * MCP prompts: ready-made messages that the user picks from a menu in the client.
 *
 * <p>A prompt does no work itself. It returns text that is sent to Claude as if the user had typed it.
 */
@Component
public class TaskPrompts {

    /** The MCP specification caps a completion response at 100 values. */
    private static final int MAX_COMPLETIONS = 100;

    private final TaskService tasks;

    public TaskPrompts(TaskService tasks) {
        this.tasks = tasks;
    }

    /** Asks Claude to plan the day. The optional hours are added to the message if given. */
    @McpPrompt(name = "plan_my_day", title = "Plan my day",
            description = "Turn the open tasks into a plan for today")
    public PromptMessage planMyDay(
            @McpArg(name = "hours", description = "Hours available today", required = false) String hours) {
        String available = hours == null || hours.isBlank() ? "" : " I have " + hours.strip() + " hours available.";
        return userMessage("""
                Plan my day from my open tasks.%s
                Use the list_tasks tool to read them. Put overdue and HIGH priority work first, \
                and say which tasks should wait.""".formatted(available));
    }

    /** Loads the chosen task and puts its details into the message. */
    @McpPrompt(name = "break_down_task", title = "Break down a task",
            description = "Split one task into smaller steps")
    public PromptMessage breakDownTask(
            @McpArg(name = "taskId", description = "Id of the task to split", required = true) String taskId) {
        TaskView task = tasks.get(TaskIds.parse(taskId));
        return userMessage("""
                Break this task into 3 to 7 concrete steps.

                Title: %s
                Details: %s

                Show me the steps first. Once I agree, add each one with the create_task tool.""".formatted(
                task.title(), task.description() == null ? "(none)" : task.description()));
    }

    /** Suggests ids while the user fills in the taskId argument of break_down_task. */
    @McpComplete(prompt = "break_down_task")
    public List<String> completeTaskId(String prefix) {
        return tasks.listOpen().stream()
                .map(task -> String.valueOf(task.id()))
                .filter(id -> id.startsWith(prefix))
                .limit(MAX_COMPLETIONS)
                .toList();
    }

    /** Role.USER means the text is treated as coming from the user. */
    private static PromptMessage userMessage(String text) {
        return PromptMessage.builder(Role.USER, TextContent.builder(text).build()).build();
    }

}
