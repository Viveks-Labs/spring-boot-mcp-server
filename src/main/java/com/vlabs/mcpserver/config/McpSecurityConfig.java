package com.vlabs.mcpserver.config;

import java.net.InetAddress;
import java.net.UnknownHostException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Turns on the security filter. Applies to HTTP only; in STDIO mode there is no web server to protect. */
@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class McpSecurityConfig {

    /** Attaches the filter to the MCP address (/mcp) only. The @Value inputs come from application.yml. */
    @Bean
    FilterRegistrationBean<McpEndpointSecurityFilter> mcpEndpointSecurityFilter(McpSecurityProperties properties,
            @Value("${server.address:}") String serverAddress,
            @Value("${spring.ai.mcp.server.streamable-http.mcp-endpoint:/mcp}") String endpoint)
            throws UnknownHostException {
        requireKeyWhenExposed(properties, serverAddress);
        var registration = new FilterRegistrationBean<>(new McpEndpointSecurityFilter(properties));
        registration.addUrlPatterns(endpoint, endpoint + "/*");
        return registration;
    }

    /** Refuses to start an open server that other machines could reach. */
    static void requireKeyWhenExposed(McpSecurityProperties properties, String serverAddress)
            throws UnknownHostException {
        // A loopback address such as 127.0.0.1 can only be reached from this computer.
        boolean loopbackOnly = !serverAddress.isBlank() && InetAddress.getByName(serverAddress).isLoopbackAddress();
        if (!loopbackOnly && !properties.hasApiKey()) {
            throw new IllegalStateException("The server would listen on a network address without authentication. "
                    + "Set MCP_API_KEY, or keep SERVER_ADDRESS=127.0.0.1.");
        }
    }

}
