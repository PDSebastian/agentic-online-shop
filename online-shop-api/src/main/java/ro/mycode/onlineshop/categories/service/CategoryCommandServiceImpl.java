package ro.mycode.onlineshop.categories.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.mycode.onlineshop.categories.dto.CategoryRequest;
import ro.mycode.onlineshop.categories.dto.CategoryResponse;
import ro.mycode.onlineshop.categories.exceptions.CategoryAlreadyExistsException;
import ro.mycode.onlineshop.categories.exceptions.CategoryInUseException;
import ro.mycode.onlineshop.categories.exceptions.CategoryNotFoundException;
import ro.mycode.onlineshop.categories.mapper.CategoryMapper;
import ro.mycode.onlineshop.categories.model.Category;
import ro.mycode.onlineshop.categories.repository.CategoryRepository;
import ro.mycode.onlineshop.products.repository.ProductRepository;

@Service
@RequiredArgsConstructor
@Transactional
public class CategoryCommandServiceImpl implements CategoryCommandService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    @Override
    public CategoryResponse create(CategoryRequest request) {
        if (categoryRepository.existsByName(request.name())) {
            throw new CategoryAlreadyExistsException(request.name());
        }
        Category saved = categoryRepository.save(CategoryMapper.toEntity(request));
        return CategoryMapper.toResponse(saved);
    }

    @Override
    public CategoryResponse update(Long id, CategoryRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new CategoryNotFoundException(id));
        if (categoryRepository.existsByNameAndIdNot(request.name(), id)) {
            throw new CategoryAlreadyExistsException(request.name());
        }
        CategoryMapper.copyToEntity(request, category);
        return CategoryMapper.toResponse(categoryRepository.save(category));
    }

    @Override
    public void delete(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new CategoryNotFoundException(id));
        if (productRepository.existsByCategoryId(id)) {
            throw new CategoryInUseException(id);
        }
        categoryRepository.delete(category);
    }
}
