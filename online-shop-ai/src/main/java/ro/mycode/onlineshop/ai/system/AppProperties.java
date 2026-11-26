package ro.mycode.onlineshop.ai.system;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app")
public record AppProperties(@Valid Jwt jwt, @Valid Shop shop, Cors cors) {

    public record Jwt(@NotBlank @Size(min = 32) String secret) {
    }

    public record Shop(@NotBlank String apiUrl) {
    }

    public record Cors(List<String> allowedOrigins) {
    }
}
