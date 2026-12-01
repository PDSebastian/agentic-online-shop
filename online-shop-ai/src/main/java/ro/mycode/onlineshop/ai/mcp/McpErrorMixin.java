package ro.mycode.onlineshop.ai.mcp;

import com.fasterxml.jackson.annotation.JsonValue;
import io.modelcontextprotocol.spec.McpError;
import io.modelcontextprotocol.spec.McpSchema;
import org.springframework.boot.jackson.JacksonMixin;

@JacksonMixin(McpError.class)
abstract class McpErrorMixin {

    @JsonValue
    abstract McpSchema.JSONRPCResponse.JSONRPCError getJsonRpcError();
}
