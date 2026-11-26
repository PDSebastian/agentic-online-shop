package ro.mycode.onlineshop.ai.assistant;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import ro.mycode.onlineshop.ai.assistant.dto.IndexResponse;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.rag.index-on-startup", havingValue = "true")
public class KnowledgeStartupIndexer implements ApplicationRunner {

    private final IndexService indexService;

    @Override
    public void run(ApplicationArguments arguments) {
        if (indexService.isEmpty()) {
            IndexResponse result = indexService.reindexKnowledge();
            log.info("Indexed {} knowledge documents in {} chunks", result.documents(), result.chunks());
        }
    }
}
