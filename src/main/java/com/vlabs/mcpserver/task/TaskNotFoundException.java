package com.vlabs.mcpserver.task;

/** The message is returned to the AI client, so it says what to do next. */
public class TaskNotFoundException extends RuntimeException {

    public TaskNotFoundException(long id) {
        super("No task with id " + id + ". Call list_tasks to see the existing ids.");
    }

}
