package ro.mycode.onlineshop.ai.mcp;

import io.modelcontextprotocol.json.schema.JsonSchemaValidator;
import java.util.LinkedHashMap;
import java.util.Map;

public class StrictToolInputValidator implements JsonSchemaValidator {

    private final JsonSchemaValidator delegate;

    public StrictToolInputValidator(JsonSchemaValidator delegate) {
        this.delegate = delegate;
    }

    @Override
    public ValidationResponse validate(Map<String, Object> schema, Object content) {
        Map<String, Object> strictSchema = new LinkedHashMap<>(schema);
        strictSchema.putIfAbsent("additionalProperties", false);
        return delegate.validate(strictSchema, content);
    }
}
