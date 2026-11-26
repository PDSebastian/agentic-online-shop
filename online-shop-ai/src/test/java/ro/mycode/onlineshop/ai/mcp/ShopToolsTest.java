package ro.mycode.onlineshop.ai.mcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ro.mycode.onlineshop.ai.shop.ShopApiClient;
import ro.mycode.onlineshop.ai.shop.ShopApiException;
import ro.mycode.onlineshop.ai.shop.ShopFixtures;
import ro.mycode.onlineshop.ai.shop.dto.OrderResponse;
import ro.mycode.onlineshop.ai.shop.dto.PageResponse;
import ro.mycode.onlineshop.ai.shop.dto.ProductResponse;

@ExtendWith(MockitoExtension.class)
class ShopToolsTest {

    @Mock
    private ShopApiClient shopApiClient;

    @InjectMocks
    private ShopTools shopTools;

    @Test
    void searchProductsUsesFirstPageWhenPageIsOmitted() {
        // Arrange
        PageResponse<ProductResponse> page = new PageResponse<>(List.of(ShopFixtures.keyboard()), 0, 12, 1, 1);
        when(shopApiClient.searchProducts("keyboard", null, 0)).thenReturn(page);

        // Act
        PageResponse<ProductResponse> result = shopTools.searchProducts("keyboard", null, null);

        // Assert
        assertThat(result.content()).extracting(ProductResponse::name).containsExactly("Mechanical Keyboard");
    }

    @Test
    void getProductReturnsTheProduct() {
        // Arrange
        when(shopApiClient.getProduct(1L)).thenReturn(ShopFixtures.keyboard());

        // Act
        ProductResponse product = shopTools.getProduct(1L);

        // Assert
        assertThat(product).isEqualTo(ShopFixtures.keyboard());
    }

    @Test
    void getProductPropagatesApiError() {
        // Arrange
        when(shopApiClient.getProduct(99L)).thenThrow(new ShopApiException(404, "Product with id 99 was not found"));

        // Act + Assert
        assertThatThrownBy(() -> shopTools.getProduct(99L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Shop API answered with status 404")
                .hasRootCauseMessage("Product with id 99 was not found");
    }

    @Test
    void listCategoriesReturnsCategories() {
        // Arrange
        when(shopApiClient.listCategories()).thenReturn(List.of(ShopFixtures.peripherals()));

        // Act
        var categories = shopTools.listCategories();

        // Assert
        assertThat(categories).containsExactly(ShopFixtures.peripherals());
    }

    @Test
    void listMyOrdersReturnsOrders() {
        // Arrange
        when(shopApiClient.listMyOrders()).thenReturn(List.of(ShopFixtures.order()));

        // Act
        List<OrderResponse> orders = shopTools.listMyOrders();

        // Assert
        assertThat(orders).extracting(OrderResponse::id).containsExactly(7L);
    }

    @Test
    void getOrderPropagatesForbiddenFromApi() {
        // Arrange
        when(shopApiClient.getOrder(8L)).thenThrow(new ShopApiException(404, "Order with id 8 was not found"));

        // Act + Assert
        assertThatThrownBy(() -> shopTools.getOrder(8L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Shop API answered with status 404")
                .hasRootCauseMessage("Order with id 8 was not found");
    }
}
