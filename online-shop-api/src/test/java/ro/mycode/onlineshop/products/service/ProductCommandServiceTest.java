package ro.mycode.onlineshop.products.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ro.mycode.onlineshop.categories.CategoryFixtures;
import ro.mycode.onlineshop.categories.exceptions.CategoryNotFoundException;
import ro.mycode.onlineshop.categories.repository.CategoryRepository;
import ro.mycode.onlineshop.products.ProductFixtures;
import ro.mycode.onlineshop.products.dto.ProductRequest;
import ro.mycode.onlineshop.products.dto.ProductResponse;
import ro.mycode.onlineshop.products.exceptions.ProductAlreadyExistsException;
import ro.mycode.onlineshop.products.exceptions.ProductNotFoundException;
import ro.mycode.onlineshop.products.model.Product;
import ro.mycode.onlineshop.products.repository.ProductRepository;

@ExtendWith(MockitoExtension.class)
class ProductCommandServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private ProductCommandServiceImpl productCommandService;

    @Test
    void createSavesProductWhenNameIsFree() {
        // Arrange
        when(productRepository.existsByName("Mechanical Keyboard")).thenReturn(false);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(CategoryFixtures.peripherals(1L)));
        when(productRepository.save(any(Product.class))).thenReturn(ProductFixtures.keyboard(1L));

        // Act
        ProductResponse created = productCommandService.create(ProductFixtures.keyboardRequest());

        // Assert
        assertThat(created).isEqualTo(ProductFixtures.keyboardResponse(1L));
    }

    @Test
    void createThrowsWhenNameIsTaken() {
        // Arrange
        when(productRepository.existsByName("Mechanical Keyboard")).thenReturn(true);

        // Act + Assert
        assertThatThrownBy(() -> productCommandService.create(ProductFixtures.keyboardRequest()))
                .isInstanceOf(ProductAlreadyExistsException.class)
                .hasMessage("Product with name 'Mechanical Keyboard' already exists");
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void updateCopiesRequestFieldsOntoExistingProduct() {
        // Arrange
        ProductRequest request = new ProductRequest("Compact Keyboard", "75% layout", new BigDecimal("299.00"), 5, 1L);
        when(productRepository.findById(1L)).thenReturn(Optional.of(ProductFixtures.keyboard(1L)));
        when(productRepository.existsByNameAndIdNot("Compact Keyboard", 1L)).thenReturn(false);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(CategoryFixtures.peripherals(1L)));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        productCommandService.update(1L, request);

        // Assert
        ArgumentCaptor<Product> saved = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(saved.capture());
        assertThat(saved.getValue().getName()).isEqualTo("Compact Keyboard");
        assertThat(saved.getValue().getDescription()).isEqualTo("75% layout");
        assertThat(saved.getValue().getPrice()).isEqualByComparingTo("299.00");
        assertThat(saved.getValue().getStock()).isEqualTo(5);
        assertThat(saved.getValue().getCategory().getId()).isEqualTo(1L);
    }

    @Test
    void createThrowsWhenCategoryIsMissing() {
        // Arrange
        when(productRepository.existsByName("Mechanical Keyboard")).thenReturn(false);
        when(categoryRepository.findById(1L)).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> productCommandService.create(ProductFixtures.keyboardRequest()))
                .isInstanceOf(CategoryNotFoundException.class)
                .hasMessage("Category with id 1 was not found");
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void updateThrowsWhenCategoryIsMissing() {
        // Arrange
        when(productRepository.findById(1L)).thenReturn(Optional.of(ProductFixtures.keyboard(1L)));
        when(productRepository.existsByNameAndIdNot("Mechanical Keyboard", 1L)).thenReturn(false);
        when(categoryRepository.findById(1L)).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> productCommandService.update(1L, ProductFixtures.keyboardRequest()))
                .isInstanceOf(CategoryNotFoundException.class);
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void updateThrowsWhenProductIsMissing() {
        // Arrange
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> productCommandService.update(99L, ProductFixtures.keyboardRequest()))
                .isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    void updateThrowsWhenNameBelongsToAnotherProduct() {
        // Arrange
        when(productRepository.findById(2L)).thenReturn(Optional.of(ProductFixtures.mouse(2L)));
        when(productRepository.existsByNameAndIdNot("Mechanical Keyboard", 2L)).thenReturn(true);

        // Act + Assert
        assertThatThrownBy(() -> productCommandService.update(2L, ProductFixtures.keyboardRequest()))
                .isInstanceOf(ProductAlreadyExistsException.class);
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void deleteRemovesExistingProduct() {
        // Arrange
        Product keyboard = ProductFixtures.keyboard(1L);
        when(productRepository.findById(1L)).thenReturn(Optional.of(keyboard));

        // Act
        productCommandService.delete(1L);

        // Assert
        verify(productRepository).delete(keyboard);
    }

    @Test
    void deleteThrowsWhenProductIsMissing() {
        // Arrange
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> productCommandService.delete(99L))
                .isInstanceOf(ProductNotFoundException.class);
    }
}
