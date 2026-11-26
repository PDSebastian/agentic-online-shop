package ro.mycode.onlineshop.products.service;

import ro.mycode.onlineshop.products.dto.ProductResponse;
import ro.mycode.onlineshop.products.dto.ProductSearchRequest;
import ro.mycode.onlineshop.system.PageResponse;

public interface ProductQueryService {

    PageResponse<ProductResponse> search(ProductSearchRequest request);

    ProductResponse findById(Long id);
}
