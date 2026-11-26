package ro.mycode.onlineshop.categories.service;

import java.util.List;
import ro.mycode.onlineshop.categories.dto.CategoryResponse;

public interface CategoryQueryService {

    List<CategoryResponse> findAll();

    CategoryResponse findById(Long id);
}
