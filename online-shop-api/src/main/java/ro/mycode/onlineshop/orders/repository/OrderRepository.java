package ro.mycode.onlineshop.orders.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import ro.mycode.onlineshop.orders.model.Order;

public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {

    @Override
    @EntityGraph(attributePaths = "user")
    Page<Order> findAll(Specification<Order> specification, Pageable pageable);

    List<Order> findAllByUserIdOrderByCreatedAtDescIdDesc(Long userId);

    Optional<Order> findByIdAndUserId(Long id, Long userId);
}
