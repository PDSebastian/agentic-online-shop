package ro.mycode.onlineshop.ai.assistant;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import ro.mycode.onlineshop.ai.assistant.dto.AskResponse;
import ro.mycode.onlineshop.ai.assistant.dto.Passage;
import ro.mycode.onlineshop.ai.assistant.dto.SourceResponse;
import ro.mycode.onlineshop.ai.assistant.exceptions.AssistantUnavailableException;

@Service
public class AssistantService {

    static final String NO_INFORMATION = "Nu am această informație în documentele magazinului.";
    static final String SYSTEM_PROMPT = """
            You are the customer assistant of an online shop.
            Answer only from the numbered passages given by the user. Never use outside knowledge.
            If the passages do not contain the answer, say that you do not have this information.
            Answer in the language of the question, briefly and with the concrete figures from the passages.
            Write plain text only: no Markdown, so no asterisks, no # headings and no lists with dashes; use short sentences.
            Cite the passages you used as [1], [2], matching the numbers of the passages given by the user.
            """;
    private static final int EXCERPT_CHARS = 200;

    private final SearchService searchService;
    private final ChatModel chatModel;
    private final String apiKey;

    public AssistantService(SearchService searchService,
                            ChatModel chatModel,
                            @Value("${spring.ai.anthropic.api-key:}") String apiKey) {
        this.searchService = searchService;
        this.chatModel = chatModel;
        this.apiKey = apiKey;
    }

    public AskResponse ask(String question) {
        if (apiKey.isBlank()) {
            throw new AssistantUnavailableException("The assistant is not configured: ANTHROPIC_API_KEY is missing");
        }
        List<Passage> passages = searchService.search(question);
        if (passages.isEmpty()) {
            return new AskResponse(NO_INFORMATION, List.of());
        }
        Prompt prompt = new Prompt(List.of(new SystemMessage(SYSTEM_PROMPT), new UserMessage(userText(question, passages))));
        String answer = chatModel.call(prompt).getResult().getOutput().getText();
        return new AskResponse(answer, passages.stream().map(this::toSource).toList());
    }

    private String userText(String question, List<Passage> passages) {
        String numbered = IntStream.range(0, passages.size())
                .mapToObj(index -> "[%d] %s\n%s".formatted(index + 1, passages.get(index).title(), passages.get(index).text()))
                .collect(Collectors.joining("\n\n"));
        return "Passages:\n\n" + numbered + "\n\nQuestion: " + question;
    }

    private SourceResponse toSource(Passage passage) {
        String text = passage.text().replaceAll("\\s+", " ");
        String excerpt = text.length() <= EXCERPT_CHARS ? text : text.substring(0, EXCERPT_CHARS) + "...";
        return new SourceResponse(passage.title(), excerpt);
    }
}
