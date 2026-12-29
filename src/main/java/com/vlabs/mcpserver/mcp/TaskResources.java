package com.vlabs.mcpserver.mcp;

import com.vlabs.mcpserver.task.TaskService;
import tools.jackson.databind.json.JsonMapper;

import org.springframework.ai.mcp.annotation.McpResource;
import org.springframework.stereotype.Component;

/**
 * MCP resources: read-only data with an address, such as tasks://open.
 *
 * <p>The difference from a tool: Claude decides when to call a tool, while a resource is usually
 * attached to the chat by the user.
 */
@Component
public class TaskResources {

    private final TaskService tasks;
    private final JsonMapper jsonMapper;

    public TaskResources(TaskService tasks, JsonMapper jsonMapper) {
        this.tasks = tasks;
        this.jsonMapper = jsonMapper;
    }

    /** All unfinished tasks. JsonMapper turns the Java objects into JSON text. */
    @McpResource(uri = "tasks://open", name = "open-tasks", title = "Open tasks",
            description = "Every task that is not DONE, as JSON", mimeType = "application/json")
    public String openTasks() {
        return jsonMapper.writeValueAsString(tasks.listOpen());
    }

    /** The {id} in the URI makes this a resource template, listed by resources/templates/list. */
    @McpResource(uri = "tasks://task/{id}", name = "task", title = "Task by id",
            description = "One task as JSON", mimeType = "application/json")
    public String task(String id) {
        return jsonMapper.writeValueAsString(tasks.get(TaskIds.parse(id)));
    }

}
