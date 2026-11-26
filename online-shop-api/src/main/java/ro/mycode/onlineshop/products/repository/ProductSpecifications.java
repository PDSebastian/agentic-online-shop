package ro.mycode.onlineshop.products.repository;

import org.springframework.data.jpa.domain.Specification;
import ro.mycode.onlineshop.products.model.Product;

public final class ProductSpecifications {

    private ProductSpecifications() {
    }

    public static Specification<Product> hasCategory(Long categoryId) {
        return (root, query, builder) -> categoryId == null
                ? null
                : builder.equal(root.get("category").get("id"), categoryId);
    }

    public static Specification<Product> nameContains(String search) {
        return (root, query, builder) -> search == null || search.isBlank()
                ? null
                : builder.like(builder.lower(root.get("name")), "%" + search.trim().toLowerCase() + "%");
    }
}
