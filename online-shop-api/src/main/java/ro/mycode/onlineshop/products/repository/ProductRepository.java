package ro.mycode.onlineshop.products.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import ro.mycode.onlineshop.products.model.Product;

public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findAllByOrderByNameAsc();

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Long id);
}
