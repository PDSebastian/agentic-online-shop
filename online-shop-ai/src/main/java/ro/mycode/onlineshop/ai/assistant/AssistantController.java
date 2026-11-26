package ro.mycode.onlineshop.ai.assistant;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ro.mycode.onlineshop.ai.assistant.dto.AskRequest;
import ro.mycode.onlineshop.ai.assistant.dto.AskResponse;
import ro.mycode.onlineshop.ai.assistant.dto.IndexResponse;

@RestController
@RequestMapping("/api/assistant")
@RequiredArgsConstructor
public class AssistantController {

    private final AssistantService assistantService;
    private final IndexService indexService;

    @PostMapping("/ask")
    public AskResponse ask(@Valid @RequestBody AskRequest request) {
        return assistantService.ask(request.question());
    }

    @PostMapping("/index")
    public IndexResponse index() {
        return indexService.reindexAll();
    }
}
