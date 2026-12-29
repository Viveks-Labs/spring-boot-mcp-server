package com.vlabs.mcpserver.mcp;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.CompleteRequest;
import io.modelcontextprotocol.spec.McpSchema.GetPromptRequest;
import io.modelcontextprotocol.spec.McpSchema.Prompt;
import io.modelcontextprotocol.spec.McpSchema.PromptReference;
import io.modelcontextprotocol.spec.McpSchema.ReadResourceRequest;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import io.modelcontextprotocol.spec.McpSchema.TextResourceContents;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Starts the server and talks to it over HTTP with a real MCP client. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = { "app.seed-demo-data=false", "app.mcp.security.api-key=test-key",
                "spring.datasource.url=jdbc:h2:mem:mcp-test;DB_CLOSE_DELAY=-1" })
class McpServerIntegrationTest {

    private static final JsonMapper JSON = JsonMapper.shared();

    @TempDir
    static Path sharedFolder;

    @DynamicPropertySource
    static void useTemporaryFolder(DynamicPropertyRegistry registry) {
        registry.add("app.files.root", () -> sharedFolder.getParent().toString());
        registry.add("app.files.file-folder", () -> sharedFolder.getFileName().toString());
    }

    @LocalServerPort
    private int port;

    private McpSyncClient client;

    @BeforeEach
    void connect() {
        client = clientWithKey("test-key");
        client.initialize();
    }

    @AfterEach
    void disconnect() {
        client.close();
    }

    @Test
    void advertisesToolsResourcesAndPrompts() {
        assertThat(client.listTools().tools()).extracting(Tool::name)
            .containsExactlyInAnyOrder("create_task", "list_tasks", "get_task", "update_task", "delete_task",
                    "summarize_tasks", "list_files", "read_file");
        assertThat(client.listResources().resources()).anyMatch(r -> r.uri().equals("tasks://open"));
        assertThat(client.listResourceTemplates().resourceTemplates())
            .anyMatch(t -> t.uriTemplate().equals("tasks://task/{id}"));
        assertThat(client.listPrompts().prompts()).extracting(Prompt::name)
            .containsExactlyInAnyOrder("plan_my_day", "break_down_task");
    }

    @Test
    void taskLifecycle() {
        JsonNode created = callJson("create_task",
                Map.of("title", "Ship it", "priority", "HIGH", "dueDate", "2099-01-31"));
        long id = created.get("id").asLong();
        assertThat(created.get("priority").asString()).isEqualTo("HIGH");
        assertThat(created.get("dueDate").asString()).isEqualTo("2099-01-31");

        assertThat(callJson("list_tasks", Map.of("status", "TODO")).toString()).contains("Ship it");
        assertThat(callJson("update_task", Map.of("id", id, "status", "DONE")).get("status").asString())
            .isEqualTo("DONE");

        assertThat(call("delete_task", Map.of("id", id)).isError()).isNotEqualTo(true);
        CallToolResult missing = call("get_task", Map.of("id", id));
        assertThat(missing.isError()).isTrue();
        assertThat(text(missing)).contains("No task with id " + id);
    }

    @Test
    void invalidInputIsReportedAsAToolError() {
        assertThat(call("create_task", Map.of("title", " ")).isError()).isTrue();
        assertThat(call("create_task", Map.of("title", "x", "priority", "URGENT")).isError()).isTrue();
    }

    @Test
    void readsResourcesPromptsAndCompletions() {
        String id = callJson("create_task", Map.of("title", "Paint the fence")).get("id").asString();

        var resource = client.readResource(ReadResourceRequest.builder("tasks://task/" + id).build());
        assertThat(((TextResourceContents) resource.contents().get(0)).text()).contains("Paint the fence");

        var prompt = client
            .getPrompt(GetPromptRequest.builder("break_down_task").arguments(Map.of("taskId", id)).build());
        assertThat(((TextContent) prompt.messages().get(0).content()).text()).contains("Paint the fence");

        var completion = client.completeCompletion(CompleteRequest
            .builder(new PromptReference("break_down_task"), new CompleteRequest.CompleteArgument("taskId", id))
            .build());
        assertThat(completion.completion().values()).contains(id);
    }

    @Test
    void readsFilesFromTheSharedFolder() throws Exception {
        Files.writeString(sharedFolder.resolve("notes.txt"), "Hello from a file");

        assertThat(text(call("list_files", Map.of()))).contains("notes.txt");
        assertThat(text(call("read_file", Map.of("path", "notes.txt")))).isEqualTo("Hello from a file");
        assertThat(call("read_file", Map.of("path", "../secret.txt")).isError()).isTrue();
    }

    @Test
    void rejectsClientsWithTheWrongKey() {
        try (McpSyncClient intruder = clientWithKey("wrong")) {
            assertThatThrownBy(intruder::initialize).isInstanceOf(RuntimeException.class);
        }
    }

    private McpSyncClient clientWithKey(String key) {
        var transport = HttpClientStreamableHttpTransport.builder("http://127.0.0.1:" + port)
            .endpoint("/mcp")
            .httpRequestCustomizer((request, method, uri, body, context) -> request.header("Authorization",
                    "Bearer " + key))
            .build();
        return McpClient.sync(transport).build();
    }

    private CallToolResult call(String tool, Map<String, Object> arguments) {
        return client.callTool(CallToolRequest.builder(tool).arguments(arguments).build());
    }

    private JsonNode callJson(String tool, Map<String, Object> arguments) {
        CallToolResult result = call(tool, arguments);
        assertThat(result.isError()).as(text(result)).isNotEqualTo(true);
        return JSON.readTree(text(result));
    }

    private static String text(CallToolResult result) {
        return ((TextContent) result.content().get(0)).text();
    }

}
