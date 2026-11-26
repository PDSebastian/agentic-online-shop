package ro.mycode.onlineshop.ai.assistant;

import java.util.List;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import ro.mycode.onlineshop.ai.assistant.dto.Passage;
import ro.mycode.onlineshop.ai.system.RagProperties;

@Service
public class SearchService {

    private final VectorStore vectorStore;
    private final int topK;
    private final double similarityThreshold;

    public SearchService(VectorStore vectorStore, RagProperties properties) {
        this.vectorStore = vectorStore;
        this.topK = properties.topK();
        this.similarityThreshold = properties.similarityThreshold();
    }

    public List<Passage> search(String question) {
        SearchRequest request = SearchRequest.builder()
                .query(Embeddings.QUERY_PREFIX + question)
                .topK(topK)
                .similarityThreshold(similarityThreshold)
                .build();
        return vectorStore.similaritySearch(request).stream().map(this::toPassage).toList();
    }

    private Passage toPassage(Document document) {
        String title = String.valueOf(document.getMetadata().get(Chunker.TITLE));
        return new Passage(title, document.getText().substring(Embeddings.PASSAGE_PREFIX.length()), document.getScore());
    }
}
