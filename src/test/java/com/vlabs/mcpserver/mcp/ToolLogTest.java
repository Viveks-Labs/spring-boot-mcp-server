package com.vlabs.mcpserver.mcp;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(OutputCaptureExtension.class)
class ToolLogTest {

    private final ToolLog toolLog = new ToolLog();

    @Test
    void logsSuccessWithoutTheResult(CapturedOutput output) {
        String result = toolLog.run("read_file", "path=a.txt", () -> "private text");

        assertThat(result).isEqualTo("private text");
        assertThat(output).contains("INFO", "read_file OK", "path=a.txt").doesNotContain("private text");
    }

    @Test
    void logsAnExpectedProblemAndPassesItOn(CapturedOutput output) {
        IllegalArgumentException problem = new IllegalArgumentException("No file 'a.txt'");

        assertThatThrownBy(() -> toolLog.run("read_file", "path=a.txt", () -> {
            throw problem;
        })).isSameAs(problem);
        assertThat(output).contains("WARN", "read_file FAILED", "No file 'a.txt'");
    }

    @Test
    void logsAnUnexpectedProblemInFull(CapturedOutput output) {
        RuntimeException problem = new IllegalStateException("disk trouble");

        assertThatThrownBy(() -> toolLog.run("list_files", "", () -> {
            throw problem;
        })).isSameAs(problem);
        assertThat(output).contains("ERROR", "list_files ERROR", "java.lang.IllegalStateException: disk trouble");
    }

    @Test
    void keepsEachEntryOnOneShortLine() {
        assertThat(ToolLog.clean("a\r\nb\tc")).isEqualTo("a b c");
        assertThat(ToolLog.clean("x".repeat(1000))).hasSize(303).endsWith("...");
        assertThat(ToolLog.clean(null)).isEmpty();
    }

}
