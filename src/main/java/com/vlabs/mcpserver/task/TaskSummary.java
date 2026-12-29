package com.vlabs.mcpserver.task;

/** Task counts. "overdue" counts unfinished tasks whose due date has passed. */
public record TaskSummary(long total, long todo, long inProgress, long done, long overdue) {
}
