package com.vlabs.mcpserver.config;

import java.util.List;

import org.junit.jupiter.api.Test;

import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class McpEndpointSecurityTest {

    private static final McpSecurityProperties OPEN = new McpSecurityProperties("", List.of());
    private static final McpSecurityProperties SECURED = new McpSecurityProperties("secret",
            List.of("https://app.example.com"));

    @Test
    void withoutAKeyRequestsPass() throws Exception {
        assertThat(statusFor(OPEN, null, null)).isEqualTo(200);
    }

    @Test
    void withAKeyOnlyTheRightBearerTokenPasses() throws Exception {
        assertThat(statusFor(SECURED, null, null)).isEqualTo(401);
        assertThat(statusFor(SECURED, "Bearer wrong", null)).isEqualTo(401);
        assertThat(statusFor(SECURED, "secret", null)).isEqualTo(401);
        assertThat(statusFor(SECURED, "Bearer secret", null)).isEqualTo(200);
    }

    @Test
    void unknownBrowserOriginsAreRejected() throws Exception {
        assertThat(statusFor(OPEN, null, "https://evil.example")).isEqualTo(403);
        assertThat(statusFor(SECURED, "Bearer secret", "https://evil.example")).isEqualTo(403);
        assertThat(statusFor(SECURED, "Bearer secret", "https://app.example.com")).isEqualTo(200);
    }

    @Test
    void networkAddressRequiresAKey() {
        assertThatIllegalStateException().isThrownBy(() -> McpSecurityConfig.requireKeyWhenExposed(OPEN, "0.0.0.0"));
        assertThatIllegalStateException().isThrownBy(() -> McpSecurityConfig.requireKeyWhenExposed(OPEN, ""));
        assertThatCode(() -> McpSecurityConfig.requireKeyWhenExposed(OPEN, "127.0.0.1")).doesNotThrowAnyException();
        assertThatCode(() -> McpSecurityConfig.requireKeyWhenExposed(SECURED, "0.0.0.0")).doesNotThrowAnyException();
    }

    private static int statusFor(McpSecurityProperties properties, String authorization, String origin)
            throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/mcp");
        if (authorization != null) {
            request.addHeader("Authorization", authorization);
        }
        if (origin != null) {
            request.addHeader("Origin", origin);
        }
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        new McpEndpointSecurityFilter(properties).doFilter(request, response, chain);

        // The chain must be reached exactly when the request was accepted.
        assertThat(chain.getRequest() != null).isEqualTo(response.getStatus() == 200);
        return response.getStatus();
    }

}
