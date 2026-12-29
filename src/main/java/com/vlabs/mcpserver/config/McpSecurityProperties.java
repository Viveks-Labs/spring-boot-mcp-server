package com.vlabs.mcpserver.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * The security settings from the "app.mcp.security" section of application.yml.
 *
 * @param apiKey bearer token clients must send; blank turns the check off
 * @param allowedOrigins browser origins allowed to call the endpoint, e.g. https://app.example.com
 */
@ConfigurationProperties("app.mcp.security")
public record McpSecurityProperties(@DefaultValue("") String apiKey, @DefaultValue List<String> allowedOrigins) {

    public boolean hasApiKey() {
        return !apiKey.isBlank();
    }

    /** Hides the key if the properties are ever logged. */
    @Override
    public String toString() {
        return "McpSecurityProperties[apiKey=" + (hasApiKey() ? "***" : "") + ", allowedOrigins=" + allowedOrigins
                + "]";
    }

}
