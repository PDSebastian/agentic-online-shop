package ro.mycode.onlineshop.orders.repository;

import org.springframework.data.jpa.domain.Specification;
import ro.mycode.onlineshop.orders.model.Order;
import ro.mycode.onlineshop.orders.model.OrderStatus;

public final class OrderSpecifications {

    private OrderSpecifications() {
    }

    public static Specification<Order> hasStatus(OrderStatus status) {
        return (root, query, builder) -> status == null ? null : builder.equal(root.get("status"), status);
    }
}
