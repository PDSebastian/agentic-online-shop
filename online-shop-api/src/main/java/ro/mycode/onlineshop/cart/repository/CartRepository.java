package ro.mycode.onlineshop.cart.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import ro.mycode.onlineshop.cart.model.Cart;

public interface CartRepository extends JpaRepository<Cart, Long> {

    @EntityGraph(attributePaths = {"items", "items.product"})
    Optional<Cart> findByCustomerId(String customerId);

    @EntityGraph(attributePaths = "items")
    Optional<Cart> findWithItemsByCustomerId(String customerId);
}
