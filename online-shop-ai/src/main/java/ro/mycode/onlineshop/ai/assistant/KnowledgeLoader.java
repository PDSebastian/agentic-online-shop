package ro.mycode.onlineshop.ai.assistant;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import ro.mycode.onlineshop.ai.assistant.dto.SourceDocument;
import ro.mycode.onlineshop.ai.system.RagProperties;

@Component
public class KnowledgeLoader {

    public static final String KIND = "knowledge";

    private final Path directory;

    public KnowledgeLoader(RagProperties properties) {
        this.directory = Path.of(properties.knowledgeDir());
    }

    public List<SourceDocument> load() {
        try (Stream<Path> files = Files.list(directory)) {
            return files
                    .filter(file -> file.getFileName().toString().endsWith(".md"))
                    .sorted()
                    .map(this::read)
                    .toList();
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read knowledge directory " + directory, exception);
        }
    }

    private SourceDocument read(Path file) {
        try {
            String text = Files.readString(file);
            String title = text.lines()
                    .filter(line -> line.startsWith("# "))
                    .findFirst()
                    .map(line -> line.substring(2).strip())
                    .orElse(file.getFileName().toString());
            return new SourceDocument(KIND, title, text);
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read " + file, exception);
        }
    }
}
