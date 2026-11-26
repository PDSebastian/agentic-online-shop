package ro.mycode.onlineshop.ai.assistant;

import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import ro.mycode.onlineshop.ai.assistant.dto.IndexResponse;
import ro.mycode.onlineshop.ai.assistant.dto.SourceDocument;

@Service
@RequiredArgsConstructor
public class IndexService {

    private static final String ALL_CHUNKS = "kind != ''";
    private static final int BATCH_SIZE = 8;

    private final VectorStore vectorStore;
    private final Chunker chunker;
    private final KnowledgeLoader knowledgeLoader;
    private final CatalogLoader catalogLoader;

    public IndexResponse reindexAll() {
        List<SourceDocument> documents = new ArrayList<>(knowledgeLoader.load());
        documents.addAll(catalogLoader.load());
        return replaceAll(documents);
    }

    public IndexResponse reindexKnowledge() {
        return replaceAll(knowledgeLoader.load());
    }

    public boolean isEmpty() {
        return vectorStore.similaritySearch(SearchRequest.builder().query("test").topK(1).build()).isEmpty();
    }

    private IndexResponse replaceAll(List<SourceDocument> documents) {
        List<Document> chunks = documents.stream()
                .flatMap(document -> chunker.split(document).stream())
                .map(chunk -> new Document(Embeddings.PASSAGE_PREFIX + chunk.getText(), chunk.getMetadata()))
                .toList();
        vectorStore.delete(ALL_CHUNKS);
        for (int start = 0; start < chunks.size(); start += BATCH_SIZE) {
            vectorStore.add(chunks.subList(start, Math.min(start + BATCH_SIZE, chunks.size())));
        }
        return new IndexResponse(documents.size(), chunks.size());
    }
}
