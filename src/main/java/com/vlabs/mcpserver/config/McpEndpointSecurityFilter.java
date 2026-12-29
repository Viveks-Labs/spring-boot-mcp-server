package com.vlabs.mcpserver.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Checks every HTTP request before it reaches the MCP endpoint, which Spring AI leaves open by default.
 * Not used when Claude Desktop starts the app over STDIO, because there is no HTTP then.
 * <ul>
 * <li>Origin check: browsers send Origin, normal MCP clients don't. Rejecting unknown origins stops a
 * web page from reaching a server on localhost (DNS rebinding).</li>
 * <li>API key: when configured, requests need "Authorization: Bearer &lt;key&gt;".</li>
 * </ul>
 */
public class McpEndpointSecurityFilter extends OncePerRequestFilter {

    private static final String BEARER = "Bearer ";

    private final McpSecurityProperties properties;

    public McpEndpointSecurityFilter(McpSecurityProperties properties) {
        this.properties = properties;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        // Check 1: a web page is calling. Refuse it with 403 (Forbidden) unless its site is allowed.
        String origin = request.getHeader(HttpHeaders.ORIGIN);
        if (origin != null && !properties.allowedOrigins().contains(origin)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        // Check 2: a key is configured but the request's key is missing or wrong. Answer 401.
        if (properties.hasApiKey() && !hasValidKey(request)) {
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }
        // Both checks passed: let the request continue to the MCP endpoint.
        chain.doFilter(request, response);
    }

    /** Compares the key in the "Authorization: Bearer ..." header with the configured one. */
    private boolean hasValidKey(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.regionMatches(true, 0, BEARER, 0, BEARER.length())) {
            return false;
        }
        byte[] actual = header.substring(BEARER.length()).strip().getBytes(StandardCharsets.UTF_8);
        byte[] expected = properties.apiKey().getBytes(StandardCharsets.UTF_8);
        // Always takes the same time, so an attacker can't guess the key by measuring the response.
        return MessageDigest.isEqual(actual, expected);
    }

}
