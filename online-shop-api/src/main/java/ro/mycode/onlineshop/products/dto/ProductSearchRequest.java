package ro.mycode.onlineshop.products.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

public record ProductSearchRequest(
        Long categoryId,
        String search,
        @Min(0) Integer page,
        @Min(1) @Max(50) Integer size,
        @Pattern(regexp = "name|price|createdAt", message = "must be one of: name, price, createdAt") String sort,
        @Pattern(regexp = "asc|desc", message = "must be one of: asc, desc") String direction) {

    public ProductSearchRequest {
        page = page == null ? 0 : page;
        size = size == null ? 12 : size;
        sort = sort == null ? "name" : sort;
        direction = direction == null ? "asc" : direction;
    }
}
