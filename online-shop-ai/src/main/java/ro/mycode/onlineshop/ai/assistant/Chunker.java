package ro.mycode.onlineshop.ai.assistant;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Component;
import ro.mycode.onlineshop.ai.assistant.dto.SourceDocument;
import ro.mycode.onlineshop.ai.system.RagProperties;

@Component
public class Chunker {

    public static final String TITLE = "title";
    public static final String KIND = "kind";

    private final int maxChars;

    public Chunker(RagProperties properties) {
        this.maxChars = properties.chunkMaxChars();
    }

    public List<Document> split(SourceDocument source) {
        List<Document> chunks = new ArrayList<>();
        String heading = "";
        StringBuilder current = new StringBuilder();
        for (String block : source.text().strip().split("\\n\\s*\\n")) {
            String paragraph = block.strip();
            if (paragraph.isEmpty()) {
                continue;
            }
            if (paragraph.startsWith("#")) {
                flush(source, current, chunks);
                heading = paragraph.replaceFirst("^#+\\s*", "");
                continue;
            }
            if (current.length() > 0 && current.length() + paragraph.length() > maxChars) {
                flush(source, current, chunks);
            }
            if (current.length() == 0 && !heading.isEmpty()) {
                current.append(heading).append("\n");
            }
            current.append(paragraph).append("\n\n");
        }
        flush(source, current, chunks);
        return chunks;
    }

    private void flush(SourceDocument source, StringBuilder current, List<Document> chunks) {
        if (current.length() > 0) {
            Map<String, Object> metadata = Map.of(TITLE, source.title(), KIND, source.kind());
            chunks.add(new Document(current.toString().strip(), metadata));
            current.setLength(0);
        }
    }
}
