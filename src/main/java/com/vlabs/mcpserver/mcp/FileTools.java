package com.vlabs.mcpserver.mcp;

import java.util.List;

import com.vlabs.mcpserver.file.FileService;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

/**
 * The file tools that Claude can call.
 *
 * <p>How it works: at startup Spring AI finds each method marked with {@code @McpTool} and tells
 * Claude its name, description and inputs. When you ask something like "read notes.txt", Claude picks
 * the matching tool, this app runs the method, and the return value goes back to Claude.
 *
 * <p>These methods only pass the call on. The work is done in {@link FileService}, and
 * {@link ToolLog} records each call in the log.
 */
@Component
public class FileTools {

    private final FileService files;
    private final ToolLog toolLog;

    /** Spring passes in both objects automatically. */
    public FileTools(FileService files, ToolLog toolLog) {
        this.files = files;
        this.toolLog = toolLog;
    }

    // name        = what Claude calls the tool
    // title       = the friendly name shown to people
    // description = how Claude decides when to use it, so keep it clear
    // annotations = hints for the client: this tool only reads, changes nothing, can safely be
    //               repeated, and doesn't reach the internet
    @McpTool(name = "list_files", title = "List files",
            description = "List the files in the user's shared folder on this computer, including subfolders. "
                    + "Very large folders are cut off at a limit.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false,
                    idempotentHint = true, openWorldHint = false))
    public List<String> listFiles() {
        // toolLog.run calls files.list() and writes a log line about how it went.
        return toolLog.run("list_files", "", files::list);
    }

    // @McpToolParam describes an input, so Claude knows what to fill in from your question.
    @McpTool(name = "read_file", title = "Read file",
            description = "Read the full content of a text file in the user's shared folder on this computer. "
                    + "Works for plain text such as .txt, .md, .csv, .json and .log.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false,
                    idempotentHint = true, openWorldHint = false))
    public String readFile(
            @McpToolParam(description = "Path as returned by list_files, e.g. notes.txt") String path) {
        return toolLog.run("read_file", "path=" + path, () -> files.read(path));
    }

}
