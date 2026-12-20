package saifi.net.ebankbot.config;

import io.modelcontextprotocol.client.transport.customizer.McpSyncHttpClientRequestCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class McpSecurityConfig {

    @Bean
    public McpSyncHttpClientRequestCustomizer creditServiceApiKeyCustomizer(
            @Value("${app.credit-service.url}") String creditServiceUrl,
            @Value("${app.mcp.api-key}") String mcpApiKey) {
        String normalizedPrefix = creditServiceUrl.endsWith("/")
                ? creditServiceUrl.substring(0, creditServiceUrl.length() - 1)
                : creditServiceUrl;
        return (builder, method, endpoint, body, context) -> {
            if (endpoint != null && endpoint.toString().startsWith(normalizedPrefix)) {
                builder.header("X-MCP-API-KEY", mcpApiKey);
            }
        };
    }
}
