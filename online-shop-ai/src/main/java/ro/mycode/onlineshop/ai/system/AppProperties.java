package ro.mycode.onlineshop.ai.system;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app")
public record AppProperties(@Valid Shop shop, Cors cors, @Valid Mcp mcp) {

    public record Shop(@NotBlank String apiUrl) {
    }

    public record Cors(List<String> allowedOrigins) {
    }

    public record Mcp(@NotBlank String resourceUri, @NotBlank String clientId) {
    }
}
