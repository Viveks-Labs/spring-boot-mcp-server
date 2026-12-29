package com.vlabs.mcpserver.mcp;

import java.util.function.Supplier;

import com.vlabs.mcpserver.task.TaskNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Component;

/**
 * Writes one log line for every tool call: the tool, whether it worked, how long it took and its input.
 *
 * <pre>
 * INFO   read_file OK 18 ms | path=notes.txt
 * WARN   read_file FAILED 3 ms | path=abc.txt | No file 'abc.txt'...
 * ERROR  list_tasks ERROR 12 ms | status=any      (followed by the full exception)
 * </pre>
 *
 * <p>To log a new tool, wrap its work like the existing ones:
 *
 * <pre>
 * return toolLog.run("read_file", "path=" + path, () -> files.read(path));
 * </pre>
 *
 * <p>Results are not logged, because they can hold private text from your files. Never use
 * System.out.println instead: Claude Desktop reads the app's output as MCP messages.
 */
@Component
public class ToolLog {

    private static final Logger log = LoggerFactory.getLogger(ToolLog.class);

    private static final int MAX_LENGTH = 300;

    /**
     * Runs a tool's work and logs how it went. A failure is logged and then passed on unchanged, so
     * Claude still receives the error message.
     *
     * @param tool the tool's name
     * @param input a short description of the input
     * @param work the code that does the tool's work
     */
    public <T> T run(String tool, String input, Supplier<T> work) {
        long start = System.nanoTime();
        try {
            T result = work.get();
            log.info("{} OK {} ms | {}", tool, millisSince(start), clean(input));
            return result;
        }
        catch (IllegalArgumentException | TaskNotFoundException ex) {
            // An expected problem, such as a missing file or a blank title. The message is enough.
            log.warn("{} FAILED {} ms | {} | {}", tool, millisSince(start), clean(input), clean(ex.getMessage()));
            throw ex;
        }
        catch (RuntimeException ex) {
            // Something unexpected. Passing the exception last makes the logger write all its details.
            log.error("{} ERROR {} ms | {}", tool, millisSince(start), clean(input), ex);
            throw ex;
        }
    }

    private static long millisSince(long start) {
        return (System.nanoTime() - start) / 1_000_000;
    }

    /** Keeps each entry on one line and a sensible length, whatever text was sent to the tool. */
    static String clean(String text) {
        if (text == null) {
            return "";
        }
        String line = text.replaceAll("\\p{Cntrl}+", " ");
        return line.length() <= MAX_LENGTH ? line : line.substring(0, MAX_LENGTH) + "...";
    }

}
