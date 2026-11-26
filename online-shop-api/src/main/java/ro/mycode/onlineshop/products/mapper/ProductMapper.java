package ro.mycode.onlineshop.products.mapper;

import ro.mycode.onlineshop.categories.mapper.CategoryMapper;
import ro.mycode.onlineshop.categories.model.Category;
import ro.mycode.onlineshop.products.dto.ProductRequest;
import ro.mycode.onlineshop.products.dto.ProductResponse;
import ro.mycode.onlineshop.products.model.Product;

public final class ProductMapper {

    private ProductMapper() {
    }

    public static Product toEntity(ProductRequest request, Category category) {
        return Product.builder()
                .name(request.name())
                .description(request.description())
                .price(request.price())
                .stock(request.stock())
                .category(category)
                .build();
    }

    public static void copyToEntity(ProductRequest request, Category category, Product product) {
        product.setName(request.name());
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setStock(request.stock());
        product.setCategory(category);
    }

    public static ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getStock(),
                product.getCreatedAt(),
                CategoryMapper.toResponse(product.getCategory()));
    }
}
