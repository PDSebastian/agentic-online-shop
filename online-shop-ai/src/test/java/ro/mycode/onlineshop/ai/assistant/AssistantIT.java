package ro.mycode.onlineshop.ai.assistant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ro.mycode.onlineshop.ai.TestcontainersConfiguration;
import ro.mycode.onlineshop.ai.assistant.dto.IndexResponse;
import ro.mycode.onlineshop.ai.assistant.dto.Passage;
import ro.mycode.onlineshop.ai.security.JwtTestTokens;
import ro.mycode.onlineshop.ai.shop.ShopApiClient;
import ro.mycode.onlineshop.ai.shop.ShopFixtures;
import ro.mycode.onlineshop.ai.shop.dto.PageResponse;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = {
        "app.jwt.secret=" + JwtTestTokens.SECRET,
        "app.rag.index-on-startup=false",
        "spring.ai.anthropic.api-key="
})
class AssistantIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private IndexService indexService;

    @Autowired
    private SearchService searchService;

    @MockitoBean
    private ShopApiClient shopApiClient;

    @BeforeEach
    void indexKnowledge() {
        indexService.reindexKnowledge();
    }

    @Test
    void returnQuestionFindsThePassageFromReturnDocument() {
        // Act
        List<Passage> passages = searchService.search("Cât timp am la dispoziție ca să returnez un produs?");

        // Assert
        assertThat(passages).extracting(Passage::title).contains("Politica de retur");
        assertThat(passages).anySatisfy(passage -> assertThat(passage.text()).contains("30 de zile"));
    }

    @Test
    void deliveryQuestionFindsThePassageFromDeliveryDocument() {
        // Act
        List<Passage> passages = searchService.search("Cât costă livrarea?");

        // Assert
        assertThat(passages).extracting(Passage::title).contains("Politica de livrare");
    }

    @Test
    void unrelatedQuestionDoesNotPassTheSimilarityThreshold() {
        // Act
        List<Passage> passages = searchService.search("Care este capitala Franței?");

        // Assert
        assertThat(passages).isEmpty();
    }

    @Test
    void reindexingKnowledgeTwiceDoesNotDuplicateChunks() {
        // Act
        IndexResponse first = indexService.reindexKnowledge();
        IndexResponse second = indexService.reindexKnowledge();

        // Assert
        assertThat(second).isEqualTo(first);
        assertThat(searchService.search("Cât costă livrarea?")).extracting(Passage::text).doesNotHaveDuplicates();
    }

    @Test
    void englishCatalogIsFoundWithRomanianQuestions() {
        // Arrange
        when(shopApiClient.searchProducts(null, null, 0)).thenReturn(new PageResponse<>(
                List.of(ShopFixtures.keyboard(), ShopFixtures.wirelessMouse(), ShopFixtures.monitor4k(), ShopFixtures.headphones()),
                0, 12, 4, 1));
        indexService.reindexAll();

        // Act
        List<Passage> keyboards = searchService.search("Ce tastaturi mecanice aveți și cât costă?");
        List<Passage> mice = searchService.search("Aveți mouse fără fir?");
        List<Passage> monitors = searchService.search("Caut un monitor 4K");

        // Assert
        assertThat(keyboards).extracting(Passage::title).contains("Mechanical Keyboard");
        assertThat(keyboards).anySatisfy(passage -> assertThat(passage.text()).contains("Preț: 349.90 lei"));
        assertThat(mice).extracting(Passage::title).contains("Wireless Mouse");
        assertThat(monitors).extracting(Passage::title).contains("27 inch 4K Monitor");
    }

    @Test
    void unrelatedQuestionFindsNothingEvenWithCatalogIndexed() {
        // Arrange
        when(shopApiClient.searchProducts(null, null, 0)).thenReturn(new PageResponse<>(
                List.of(ShopFixtures.keyboard(), ShopFixtures.wirelessMouse()), 0, 12, 2, 1));
        indexService.reindexAll();

        // Act
        List<Passage> passages = searchService.search("Cum gătesc paste carbonara?");

        // Assert
        assertThat(passages).isEmpty();
    }

    @Test
    void askWithoutTokenIsUnauthorized() throws Exception {
        // Act + Assert
        mockMvc.perform(post("/api/assistant/ask").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"Cât costă livrarea?\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void askWithoutApiKeyAnswers503() throws Exception {
        // Act + Assert
        mockMvc.perform(post("/api/assistant/ask").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + JwtTestTokens.customer())
                        .content("{\"question\":\"Cât costă livrarea?\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail").value("The assistant is not configured: ANTHROPIC_API_KEY is missing"));
    }

    @Test
    void askWithBlankQuestionIsBadRequest() throws Exception {
        // Act + Assert
        mockMvc.perform(post("/api/assistant/ask").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + JwtTestTokens.customer())
                        .content("{\"question\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.question").exists());
    }

    @Test
    void indexAsCustomerIsForbidden() throws Exception {
        // Act + Assert
        mockMvc.perform(post("/api/assistant/index").header("Authorization", "Bearer " + JwtTestTokens.customer()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void indexAsAdminIndexesKnowledgeAndCatalog() throws Exception {
        // Arrange
        when(shopApiClient.searchProducts(null, null, 0))
                .thenReturn(new PageResponse<>(List.of(ShopFixtures.keyboard()), 0, 12, 1, 1));
        String admin = JwtTestTokens.token("admin@example.com", "ADMIN", List.of("PRODUCT_WRITE"));

        // Act + Assert
        mockMvc.perform(post("/api/assistant/index").header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documents").value(5))
                .andExpect(jsonPath("$.chunks").isNumber());
        assertThat(searchService.search("Mechanical Keyboard tastatură")).extracting(Passage::title)
                .contains("Mechanical Keyboard");
    }
}
