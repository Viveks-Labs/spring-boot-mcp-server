package com.vlabs.mcpserver;

import java.util.Map;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;

/**
 * Calls the running server the way an AI client would and prints the answers.
 * Start McpTaskServerApplication first, then run this class as a Java application.
 */
public class TryServer {

    public static void main(String[] args) {
        String apiKey = System.getenv("MCP_API_KEY");
        var transport = HttpClientStreamableHttpTransport.builder("http://localhost:8080")
            .endpoint("/mcp")
            .httpRequestCustomizer((request, method, uri, body, context) -> {
                if (apiKey != null && !apiKey.isBlank()) {
                    request.header("Authorization", "Bearer " + apiKey);
                }
            })
            .build();

        try (McpSyncClient client = McpClient.sync(transport).build()) {
            client.initialize();

            System.out.println("Tools:");
            client.listTools().tools().forEach(tool -> System.out.println("  " + tool.name()));

            call(client, "create_task", Map.of("title", "Created from Eclipse", "priority", "HIGH"));
            call(client, "list_tasks", Map.of());
            call(client, "summarize_tasks", Map.of());
        }
    }

    private static void call(McpSyncClient client, String tool, Map<String, Object> arguments) {
        var result = client.callTool(CallToolRequest.builder(tool).arguments(arguments).build());
        System.out.println("\n" + tool + " " + arguments);
        result.content().forEach(content -> System.out.println("  " + content));
    }

}
