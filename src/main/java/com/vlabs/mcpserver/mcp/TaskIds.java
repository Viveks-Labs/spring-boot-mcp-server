package com.vlabs.mcpserver.mcp;

/** Resource URIs and prompt arguments arrive as text, unlike typed tool arguments. */
final class TaskIds {

    private TaskIds() {
    }

    static long parse(String id) {
        try {
            return Long.parseLong(id.strip());
        }
        catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Task id must be a number, but was '" + id + "'");
        }
    }

}
