package com.vlabs.mcpserver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Starts the application.
 *
 * <p>{@code @SpringBootApplication} makes Spring search this package and its sub-packages for classes
 * marked {@code @Component}, {@code @Service} or {@code @Configuration}, create them, and connect them.
 * {@code @ConfigurationPropertiesScan} does the same for the settings classes that read application.yml.
 *
 * <p>The app can run in two ways:
 * <ul>
 * <li>Over HTTP (the default): clients connect to http://localhost:8080/mcp.</li>
 * <li>Over STDIO (--spring.profiles.active=stdio): Claude Desktop starts the app itself and talks to it
 * through standard input and output.</li>
 * </ul>
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class McpTaskServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(McpTaskServerApplication.class, args);
    }

}
