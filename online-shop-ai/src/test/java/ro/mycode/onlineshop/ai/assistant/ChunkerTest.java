package ro.mycode.onlineshop.ai.assistant;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import ro.mycode.onlineshop.ai.assistant.dto.SourceDocument;
import ro.mycode.onlineshop.ai.system.RagProperties;

class ChunkerTest {

    private final Chunker chunker = new Chunker(new RagProperties("knowledge", false, 4, 0.84, 200));

    @Test
    void eachSectionBecomesOneChunkStartingWithItsHeading() {
        // Arrange
        SourceDocument source = new SourceDocument("knowledge", "Retur", """
                # Retur

                ## Termen

                Ai 30 de zile.

                ## Cost

                Transportul costă 20 lei.
                """);

        // Act
        List<Document> chunks = chunker.split(source);

        // Assert
        assertThat(chunks).extracting(Document::getText)
                .containsExactly("Termen\nAi 30 de zile.", "Cost\nTransportul costă 20 lei.");
    }

    @Test
    void everyChunkCarriesTheDocumentTitleInMetadata() {
        // Arrange
        SourceDocument source = new SourceDocument("knowledge", "Retur", "# Retur\n\n## Termen\n\nAi 30 de zile.");

        // Act
        List<Document> chunks = chunker.split(source);

        // Assert
        assertThat(chunks.get(0).getMetadata()).containsEntry("title", "Retur").containsEntry("kind", "knowledge");
    }

    @Test
    void longSectionIsSplitOnParagraphBoundaries() {
        // Arrange
        String paragraph = "x".repeat(120);
        SourceDocument source = new SourceDocument("knowledge", "Doc", "## Long\n\n" + paragraph + "\n\n" + paragraph);

        // Act
        List<Document> chunks = chunker.split(source);

        // Assert
        assertThat(chunks).hasSize(2);
        assertThat(chunks).allSatisfy(chunk -> assertThat(chunk.getText()).startsWith("Long\n"));
    }

    @Test
    void emptyTextProducesNoChunks() {
        // Arrange
        SourceDocument source = new SourceDocument("knowledge", "Empty", "  \n ");

        // Act
        List<Document> chunks = chunker.split(source);

        // Assert
        assertThat(chunks).isEmpty();
    }
}
