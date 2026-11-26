package ro.mycode.onlineshop.products.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ro.mycode.onlineshop.products.ProductFixtures;
import ro.mycode.onlineshop.products.dto.ProductResponse;
import ro.mycode.onlineshop.products.exceptions.ProductNotFoundException;
import ro.mycode.onlineshop.products.repository.ProductRepository;

@ExtendWith(MockitoExtension.class)
class ProductQueryServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductQueryServiceImpl productQueryService;

    @Test
    void findAllReturnsProductsInRepositoryOrder() {
        // Arrange
        when(productRepository.findAllByOrderByNameAsc())
                .thenReturn(List.of(ProductFixtures.keyboard(1L), ProductFixtures.mouse(2L)));

        // Act
        List<ProductResponse> products = productQueryService.findAll();

        // Assert
        assertThat(products).extracting(ProductResponse::name)
                .containsExactly("Mechanical Keyboard", "Wireless Mouse");
    }

    @Test
    void findByIdReturnsProductWhenItExists() {
        // Arrange
        when(productRepository.findById(1L)).thenReturn(Optional.of(ProductFixtures.keyboard(1L)));

        // Act
        ProductResponse product = productQueryService.findById(1L);

        // Assert
        assertThat(product).isEqualTo(ProductFixtures.keyboardResponse(1L));
    }

    @Test
    void findByIdThrowsWhenProductIsMissing() {
        // Arrange
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> productQueryService.findById(99L))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessage("Product with id 99 was not found");
    }
}
