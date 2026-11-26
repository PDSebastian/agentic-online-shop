package ro.mycode.onlineshop.categories.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ro.mycode.onlineshop.categories.CategoryFixtures;
import ro.mycode.onlineshop.categories.dto.CategoryRequest;
import ro.mycode.onlineshop.categories.dto.CategoryResponse;
import ro.mycode.onlineshop.categories.exceptions.CategoryAlreadyExistsException;
import ro.mycode.onlineshop.categories.exceptions.CategoryInUseException;
import ro.mycode.onlineshop.categories.exceptions.CategoryNotFoundException;
import ro.mycode.onlineshop.categories.model.Category;
import ro.mycode.onlineshop.categories.repository.CategoryRepository;
import ro.mycode.onlineshop.products.repository.ProductRepository;

@ExtendWith(MockitoExtension.class)
class CategoryCommandServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private CategoryCommandServiceImpl categoryCommandService;

    @Test
    void createSavesCategoryWhenNameIsFree() {
        // Arrange
        when(categoryRepository.existsByName("Peripherals")).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenReturn(CategoryFixtures.peripherals(1L));

        // Act
        CategoryResponse created = categoryCommandService.create(CategoryFixtures.peripheralsRequest());

        // Assert
        assertThat(created).isEqualTo(CategoryFixtures.peripheralsResponse(1L));
    }

    @Test
    void createThrowsWhenNameIsTaken() {
        // Arrange
        when(categoryRepository.existsByName("Peripherals")).thenReturn(true);

        // Act + Assert
        assertThatThrownBy(() -> categoryCommandService.create(CategoryFixtures.peripheralsRequest()))
                .isInstanceOf(CategoryAlreadyExistsException.class)
                .hasMessage("Category with name 'Peripherals' already exists");
        verify(categoryRepository, never()).save(any(Category.class));
    }

    @Test
    void updateCopiesNameOntoExistingCategory() {
        // Arrange
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(CategoryFixtures.peripherals(1L)));
        when(categoryRepository.existsByNameAndIdNot("Accessories", 1L)).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        categoryCommandService.update(1L, new CategoryRequest("Accessories"));

        // Assert
        ArgumentCaptor<Category> saved = ArgumentCaptor.forClass(Category.class);
        verify(categoryRepository).save(saved.capture());
        assertThat(saved.getValue().getName()).isEqualTo("Accessories");
    }

    @Test
    void updateThrowsWhenCategoryIsMissing() {
        // Arrange
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> categoryCommandService.update(99L, CategoryFixtures.peripheralsRequest()))
                .isInstanceOf(CategoryNotFoundException.class);
    }

    @Test
    void updateThrowsWhenNameBelongsToAnotherCategory() {
        // Arrange
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(CategoryFixtures.peripherals(2L)));
        when(categoryRepository.existsByNameAndIdNot("Audio", 2L)).thenReturn(true);

        // Act + Assert
        assertThatThrownBy(() -> categoryCommandService.update(2L, new CategoryRequest("Audio")))
                .isInstanceOf(CategoryAlreadyExistsException.class);
        verify(categoryRepository, never()).save(any(Category.class));
    }

    @Test
    void deleteRemovesCategoryWithoutProducts() {
        // Arrange
        Category peripherals = CategoryFixtures.peripherals(1L);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(peripherals));
        when(productRepository.existsByCategoryId(1L)).thenReturn(false);

        // Act
        categoryCommandService.delete(1L);

        // Assert
        verify(categoryRepository).delete(peripherals);
    }

    @Test
    void deleteThrowsWhenCategoryHasProducts() {
        // Arrange
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(CategoryFixtures.peripherals(1L)));
        when(productRepository.existsByCategoryId(1L)).thenReturn(true);

        // Act + Assert
        assertThatThrownBy(() -> categoryCommandService.delete(1L))
                .isInstanceOf(CategoryInUseException.class)
                .hasMessage("Category with id 1 still has products");
        verify(categoryRepository, never()).delete(any(Category.class));
    }

    @Test
    void deleteThrowsWhenCategoryIsMissing() {
        // Arrange
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> categoryCommandService.delete(99L))
                .isInstanceOf(CategoryNotFoundException.class);
    }
}
