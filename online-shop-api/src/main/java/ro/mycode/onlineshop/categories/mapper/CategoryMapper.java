package ro.mycode.onlineshop.categories.mapper;

import ro.mycode.onlineshop.categories.dto.CategoryRequest;
import ro.mycode.onlineshop.categories.dto.CategoryResponse;
import ro.mycode.onlineshop.categories.model.Category;

public final class CategoryMapper {

    private CategoryMapper() {
    }

    public static Category toEntity(CategoryRequest request) {
        return Category.builder()
                .name(request.name())
                .build();
    }

    public static void copyToEntity(CategoryRequest request, Category category) {
        category.setName(request.name());
    }

    public static CategoryResponse toResponse(Category category) {
        return new CategoryResponse(category.getId(), category.getName());
    }
}
