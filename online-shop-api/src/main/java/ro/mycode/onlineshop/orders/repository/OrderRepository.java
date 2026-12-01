package ro.mycode.onlineshop.orders.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import ro.mycode.onlineshop.orders.model.Order;

public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {

    List<Order> findAllByCustomerIdOrderByCreatedAtDescIdDesc(String customerId);

    Optional<Order> findByIdAndCustomerId(Long id, String customerId);
}
