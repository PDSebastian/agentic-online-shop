package ro.mycode.onlineshop.products.service;

import java.util.List;
import ro.mycode.onlineshop.products.dto.ProductResponse;

public interface ProductQueryService {

    List<ProductResponse> findAll();

    ProductResponse findById(Long id);
}
