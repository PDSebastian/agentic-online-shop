package ro.mycode.onlineshop.categories.service;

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
import ro.mycode.onlineshop.categories.CategoryFixtures;
import ro.mycode.onlineshop.categories.dto.CategoryResponse;
import ro.mycode.onlineshop.categories.exceptions.CategoryNotFoundException;
import ro.mycode.onlineshop.categories.model.Category;
import ro.mycode.onlineshop.categories.repository.CategoryRepository;

@ExtendWith(MockitoExtension.class)
class CategoryQueryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private CategoryQueryServiceImpl categoryQueryService;

    @Test
    void findAllReturnsCategoriesInRepositoryOrder() {
        // Arrange
        Category audio = Category.builder().id(2L).name("Audio").build();
        when(categoryRepository.findAllByOrderByNameAsc())
                .thenReturn(List.of(audio, CategoryFixtures.peripherals(1L)));

        // Act
        List<CategoryResponse> categories = categoryQueryService.findAll();

        // Assert
        assertThat(categories).extracting(CategoryResponse::name).containsExactly("Audio", "Peripherals");
    }

    @Test
    void findByIdReturnsCategoryWhenItExists() {
        // Arrange
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(CategoryFixtures.peripherals(1L)));

        // Act
        CategoryResponse category = categoryQueryService.findById(1L);

        // Assert
        assertThat(category).isEqualTo(CategoryFixtures.peripheralsResponse(1L));
    }

    @Test
    void findByIdThrowsWhenCategoryIsMissing() {
        // Arrange
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> categoryQueryService.findById(99L))
                .isInstanceOf(CategoryNotFoundException.class)
                .hasMessage("Category with id 99 was not found");
    }
}
