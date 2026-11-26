package ro.mycode.onlineshop.ai.assistant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import ro.mycode.onlineshop.ai.assistant.dto.AskResponse;
import ro.mycode.onlineshop.ai.assistant.dto.Passage;
import ro.mycode.onlineshop.ai.assistant.exceptions.AssistantUnavailableException;

@ExtendWith(MockitoExtension.class)
class AssistantServiceTest {

    @Mock
    private SearchService searchService;

    @Mock
    private ChatModel chatModel;

    private AssistantService assistantService;

    @BeforeEach
    void setUp() {
        assistantService = new AssistantService(searchService, chatModel, "test-key");
    }

    @Test
    void passagesAreSentInThePromptAndReturnedAsSources() {
        // Arrange
        Passage passage = new Passage("Politica de retur", "Termen\nAi 30 de zile.", 0.9);
        when(searchService.search("Cât timp pot returna?")).thenReturn(List.of(passage));
        when(chatModel.call(any(Prompt.class))).thenReturn(chatResponse("Ai 30 de zile."));

        // Act
        AskResponse response = assistantService.ask("Cât timp pot returna?");

        // Assert
        ArgumentCaptor<Prompt> prompt = ArgumentCaptor.forClass(Prompt.class);
        verify(chatModel).call(prompt.capture());
        assertThat(prompt.getValue().getContents()).contains("Ai 30 de zile.", "Politica de retur", "Cât timp pot returna?");
        assertThat(response.answer()).isEqualTo("Ai 30 de zile.");
        assertThat(response.sources()).singleElement().satisfies(source -> {
            assertThat(source.title()).isEqualTo("Politica de retur");
            assertThat(source.excerpt()).isEqualTo("Termen Ai 30 de zile.");
        });
    }

    @Test
    void withoutPassagesTheModelIsNotCalled() {
        // Arrange
        when(searchService.search("Care e capitala Franței?")).thenReturn(List.of());

        // Act
        AskResponse response = assistantService.ask("Care e capitala Franței?");

        // Assert
        verify(chatModel, never()).call(any(Prompt.class));
        assertThat(response.answer()).isEqualTo(AssistantService.NO_INFORMATION);
        assertThat(response.sources()).isEmpty();
    }

    @Test
    void missingApiKeyFailsBeforeAnySearch() {
        // Arrange
        AssistantService withoutKey = new AssistantService(searchService, chatModel, " ");

        // Act + Assert
        assertThatThrownBy(() -> withoutKey.ask("Cât costă livrarea?"))
                .isInstanceOf(AssistantUnavailableException.class)
                .hasMessage("The assistant is not configured: ANTHROPIC_API_KEY is missing");
        verifyNoInteractions(searchService, chatModel);
    }

    private ChatResponse chatResponse(String text) {
        return new ChatResponse(List.of(new Generation(new AssistantMessage(text))));
    }
}
