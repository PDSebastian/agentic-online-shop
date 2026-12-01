package ro.mycode.onlineshop.ai.mcp;

import io.modelcontextprotocol.json.McpJsonDefaults;
import io.modelcontextprotocol.server.McpServer.SyncSpecification;
import org.springframework.ai.mcp.customizer.McpServerCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.context.SecurityContextHolder;

@Configuration
public class McpServerConfig {

    @Bean
    McpServerCustomizer<SyncSpecification<?>> toolVisibilityCustomizer() {
        return server -> server
                .jsonSchemaValidator(new StrictToolInputValidator(McpJsonDefaults.getSchemaValidator()))
                .addToolFilter((context, tool) ->
                        McpPermissions.isAllowed(SecurityContextHolder.getContext().getAuthentication(), tool.name()));
    }
}
