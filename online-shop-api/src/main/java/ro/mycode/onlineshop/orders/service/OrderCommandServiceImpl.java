package ro.mycode.onlineshop.orders.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.mycode.onlineshop.cart.model.Cart;
import ro.mycode.onlineshop.cart.model.CartItem;
import ro.mycode.onlineshop.cart.repository.CartRepository;
import ro.mycode.onlineshop.orders.dto.OrderResponse;
import ro.mycode.onlineshop.orders.exceptions.EmptyCartException;
import ro.mycode.onlineshop.orders.exceptions.InsufficientStockException;
import ro.mycode.onlineshop.orders.exceptions.InvalidOrderStatusTransitionException;
import ro.mycode.onlineshop.orders.exceptions.OrderNotFoundException;
import ro.mycode.onlineshop.orders.mapper.OrderMapper;
import ro.mycode.onlineshop.orders.model.Order;
import ro.mycode.onlineshop.orders.model.OrderItem;
import ro.mycode.onlineshop.orders.model.OrderStatus;
import ro.mycode.onlineshop.orders.repository.OrderRepository;
import ro.mycode.onlineshop.products.model.Product;
import ro.mycode.onlineshop.products.repository.ProductRepository;
import ro.mycode.onlineshop.users.exceptions.UserNotFoundException;
import ro.mycode.onlineshop.users.model.User;
import ro.mycode.onlineshop.users.repository.UserRepository;

@Service
@RequiredArgsConstructor
@Transactional
public class OrderCommandServiceImpl implements OrderCommandService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    @Override
    public OrderResponse place(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException(email));
        Cart cart = cartRepository.findWithItemsByUserId(user.getId())
                .filter(found -> !found.getItems().isEmpty())
                .orElseThrow(EmptyCartException::new);
        Map<Long, Product> products = lockProducts(
                cart.getItems().stream().map(item -> item.getProduct().getId()).toList());

        Order order = Order.builder().user(user).status(OrderStatus.NEW).total(BigDecimal.ZERO).build();
        for (CartItem cartItem : cart.getItems()) {
            Product product = products.get(cartItem.getProduct().getId());
            if (product.getStock() < cartItem.getQuantity()) {
                throw new InsufficientStockException(product.getName(), product.getStock(), cartItem.getQuantity());
            }
            product.setStock(product.getStock() - cartItem.getQuantity());
            order.getItems().add(OrderItem.builder()
                    .order(order)
                    .productId(product.getId())
                    .productName(product.getName())
                    .unitPrice(product.getPrice())
                    .quantity(cartItem.getQuantity())
                    .build());
        }
        order.setTotal(order.getItems().stream()
                .map(item -> item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        cart.getItems().clear();
        return OrderMapper.toResponse(orderRepository.save(order));
    }

    @Override
    public OrderResponse updateStatus(Long id, OrderStatus status) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));
        if (!order.getStatus().canTransitionTo(status)) {
            throw new InvalidOrderStatusTransitionException(id, order.getStatus(), status);
        }
        if (status == OrderStatus.CANCELLED) {
            restoreStock(order);
        }
        order.setStatus(status);
        return OrderMapper.toResponse(order);
    }

    private void restoreStock(Order order) {
        List<Long> productIds = order.getItems().stream()
                .map(OrderItem::getProductId)
                .filter(Objects::nonNull)
                .toList();
        Map<Long, Product> products = lockProducts(productIds);
        for (OrderItem item : order.getItems()) {
            Product product = item.getProductId() == null ? null : products.get(item.getProductId());
            if (product != null) {
                product.setStock(product.getStock() + item.getQuantity());
            }
        }
    }

    private Map<Long, Product> lockProducts(List<Long> productIds) {
        if (productIds.isEmpty()) {
            return Map.of();
        }
        return productRepository.findAllByIdForUpdate(productIds).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
    }
}
