package ro.mycode.onlineshop.ai.assistant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ro.mycode.onlineshop.ai.assistant.dto.SourceDocument;
import ro.mycode.onlineshop.ai.shop.ShopApiClient;
import ro.mycode.onlineshop.ai.shop.ShopFixtures;
import ro.mycode.onlineshop.ai.shop.dto.PageResponse;
import ro.mycode.onlineshop.ai.shop.dto.ProductResponse;

@ExtendWith(MockitoExtension.class)
class CatalogLoaderTest {

    @Mock
    private ShopApiClient shopApiClient;

    @InjectMocks
    private CatalogLoader catalogLoader;

    @Test
    void loadReadsEveryPageAndCreatesOneDocumentPerProduct() {
        // Arrange
        ProductResponse keyboard = ShopFixtures.keyboard();
        when(shopApiClient.searchProducts(null, null, 0)).thenReturn(new PageResponse<>(List.of(keyboard), 0, 12, 2, 2));
        when(shopApiClient.searchProducts(null, null, 1)).thenReturn(new PageResponse<>(List.of(keyboard), 1, 12, 2, 2));

        // Act
        List<SourceDocument> documents = catalogLoader.load();

        // Assert
        assertThat(documents).hasSize(2);
        assertThat(documents.get(0).title()).isEqualTo("Mechanical Keyboard");
        assertThat(documents.get(0).text()).contains("Produs: Mechanical Keyboard.", "Categorie: Keyboards (tastaturi).", "Descriere: Tactile switches, full size", "Preț: 349.90 lei. Stoc: 12 bucăți.");
    }
}
