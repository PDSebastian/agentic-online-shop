package ro.mycode.onlineshop.categories;

import ro.mycode.onlineshop.categories.dto.CategoryRequest;
import ro.mycode.onlineshop.categories.dto.CategoryResponse;
import ro.mycode.onlineshop.categories.model.Category;

public final class CategoryFixtures {

    private CategoryFixtures() {
    }

    public static CategoryRequest peripheralsRequest() {
        return new CategoryRequest("Peripherals");
    }

    public static Category peripherals(Long id) {
        return Category.builder().id(id).name("Peripherals").build();
    }

    public static CategoryResponse peripheralsResponse(Long id) {
        return new CategoryResponse(id, "Peripherals");
    }
}
