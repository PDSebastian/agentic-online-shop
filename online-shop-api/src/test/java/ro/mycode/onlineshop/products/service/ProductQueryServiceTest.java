package ro.mycode.onlineshop.products.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import ro.mycode.onlineshop.products.ProductFixtures;
import ro.mycode.onlineshop.products.dto.ProductSearchRequest;
import ro.mycode.onlineshop.products.model.Product;
import ro.mycode.onlineshop.system.PageResponse;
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
    void searchMapsPageAndBuildsPageableFromRequest() {
        // Arrange
        Page<Product> page = new PageImpl<>(List.of(ProductFixtures.keyboard(1L), ProductFixtures.mouse(2L)),
                PageRequest.of(1, 2), 5);
        when(productRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);

        // Act
        PageResponse<ProductResponse> result = productQueryService.search(
                new ProductSearchRequest(null, null, 1, 2, "price", "desc"));

        // Assert
        assertThat(result.content()).extracting(ProductResponse::name)
                .containsExactly("Mechanical Keyboard", "Wireless Mouse");
        assertThat(result.page()).isEqualTo(1);
        assertThat(result.size()).isEqualTo(2);
        assertThat(result.totalElements()).isEqualTo(5);
        assertThat(result.totalPages()).isEqualTo(3);
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(productRepository).findAll(any(Specification.class), pageable.capture());
        assertThat(pageable.getValue().getPageNumber()).isEqualTo(1);
        assertThat(pageable.getValue().getPageSize()).isEqualTo(2);
        assertThat(pageable.getValue().getSort().getOrderFor("price").getDirection()).isEqualTo(Sort.Direction.DESC);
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
