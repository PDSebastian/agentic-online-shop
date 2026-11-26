package ro.mycode.onlineshop.categories.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import ro.mycode.onlineshop.categories.model.Category;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findAllByOrderByNameAsc();

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Long id);
}
