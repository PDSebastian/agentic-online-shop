package ro.mycode.onlineshop.ai.system;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.rag")
public record RagProperties(
        @NotBlank String knowledgeDir,
        boolean indexOnStartup,
        @Min(1) int topK,
        @Min(0) @Max(1) double similarityThreshold,
        @Min(200) int chunkMaxChars) {
}
