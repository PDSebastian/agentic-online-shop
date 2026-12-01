package ro.mycode.onlineshop.products.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.mycode.onlineshop.products.dto.ProductResponse;
import ro.mycode.onlineshop.products.dto.ProductSearchRequest;
import ro.mycode.onlineshop.products.exceptions.ProductNotFoundException;
import ro.mycode.onlineshop.products.mapper.ProductMapper;
import ro.mycode.onlineshop.products.model.Product;
import ro.mycode.onlineshop.products.repository.ProductRepository;
import ro.mycode.onlineshop.products.repository.ProductSpecifications;
import ro.mycode.onlineshop.system.PageResponse;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductQueryServiceImpl implements ProductQueryService {

    private final ProductRepository productRepository;

    @Override
    public PageResponse<ProductResponse> search(ProductSearchRequest request) {
        log.info("Searching products: search={}, categoryId={}, page={}", request.search(), request.categoryId(), request.page());
        Specification<Product> specification = Specification
                .where(ProductSpecifications.hasCategory(request.categoryId()))
                .and(ProductSpecifications.nameContains(request.search()));
        Sort sort = Sort.by(Sort.Direction.fromString(request.direction()), request.sort())
                .and(Sort.by(Sort.Direction.ASC, "id"));
        Pageable pageable = PageRequest.of(request.page(), request.size(), sort);
        Page<ProductResponse> page = productRepository.findAll(specification, pageable)
                .map(ProductMapper::toResponse);
        return PageResponse.from(page);
    }

    @Override
    public ProductResponse findById(Long id) {
        return productRepository.findById(id)
                .map(ProductMapper::toResponse)
                .orElseThrow(() -> new ProductNotFoundException(id));
    }
}
