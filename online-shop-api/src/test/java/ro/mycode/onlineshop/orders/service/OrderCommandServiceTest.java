package ro.mycode.onlineshop.orders.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ro.mycode.onlineshop.cart.model.Cart;
import ro.mycode.onlineshop.cart.model.CartItem;
import ro.mycode.onlineshop.cart.repository.CartRepository;
import ro.mycode.onlineshop.orders.dto.OrderResponse;
import ro.mycode.onlineshop.orders.exceptions.EmptyCartException;
import ro.mycode.onlineshop.orders.exceptions.InsufficientStockException;
import ro.mycode.onlineshop.orders.exceptions.InvalidOrderStatusTransitionException;
import ro.mycode.onlineshop.orders.exceptions.OrderNotFoundException;
import ro.mycode.onlineshop.orders.model.Order;
import ro.mycode.onlineshop.orders.model.OrderItem;
import ro.mycode.onlineshop.orders.model.OrderStatus;
import ro.mycode.onlineshop.orders.repository.OrderRepository;
import ro.mycode.onlineshop.products.ProductFixtures;
import ro.mycode.onlineshop.products.model.Product;
import ro.mycode.onlineshop.products.repository.ProductRepository;
import ro.mycode.onlineshop.users.model.Role;
import ro.mycode.onlineshop.users.model.User;
import ro.mycode.onlineshop.users.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class OrderCommandServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private CartRepository cartRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private OrderCommandServiceImpl orderCommandService;

    private final User user = User.builder().id(7L).email("ana@example.com").role(Role.CUSTOMER).build();

    private Cart cartWith(Product product, int quantity) {
        Cart cart = Cart.builder().id(1L).user(user).items(new ArrayList<>()).build();
        cart.getItems().add(CartItem.builder().cart(cart).product(product).quantity(quantity).build());
        return cart;
    }

    private Order orderWith(OrderStatus status, Long productId, int quantity) {
        Order order = Order.builder().id(3L).user(user).status(status).total(new BigDecimal("699.80"))
                .items(new ArrayList<>()).build();
        order.getItems().add(OrderItem.builder().order(order).productId(productId)
                .productName("Mechanical Keyboard").unitPrice(new BigDecimal("349.90")).quantity(quantity).build());
        return order;
    }

    @Test
    void placeCopiesPricesDecrementsStockAndClearsCart() {
        // Arrange
        Product keyboard = ProductFixtures.keyboard(1L);
        Cart cart = cartWith(keyboard, 2);
        when(userRepository.findByEmail("ana@example.com")).thenReturn(Optional.of(user));
        when(cartRepository.findWithItemsByUserId(7L)).thenReturn(Optional.of(cart));
        when(productRepository.findAllByIdForUpdate(List.of(1L))).thenReturn(List.of(keyboard));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        OrderResponse order = orderCommandService.place("ana@example.com");

        // Assert
        assertThat(order.status()).isEqualTo(OrderStatus.NEW);
        assertThat(order.total()).isEqualByComparingTo("699.80");
        assertThat(order.customerEmail()).isEqualTo("ana@example.com");
        assertThat(order.items().getFirst().productName()).isEqualTo("Mechanical Keyboard");
        assertThat(order.items().getFirst().unitPrice()).isEqualByComparingTo("349.90");
        assertThat(keyboard.getStock()).isEqualTo(10);
        assertThat(cart.getItems()).isEmpty();
    }

    @Test
    void placeThrowsWhenUserHasNoCart() {
        // Arrange
        when(userRepository.findByEmail("ana@example.com")).thenReturn(Optional.of(user));
        when(cartRepository.findWithItemsByUserId(7L)).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> orderCommandService.place("ana@example.com"))
                .isInstanceOf(EmptyCartException.class)
                .hasMessage("Cannot place an order with an empty cart");
    }

    @Test
    void placeThrowsWhenCartHasNoItems() {
        // Arrange
        Cart emptyCart = Cart.builder().id(1L).user(user).items(new ArrayList<>()).build();
        when(userRepository.findByEmail("ana@example.com")).thenReturn(Optional.of(user));
        when(cartRepository.findWithItemsByUserId(7L)).thenReturn(Optional.of(emptyCart));

        // Act + Assert
        assertThatThrownBy(() -> orderCommandService.place("ana@example.com"))
                .isInstanceOf(EmptyCartException.class);
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void placeThrowsAndKeepsCartWhenStockIsInsufficient() {
        // Arrange
        Product keyboard = ProductFixtures.keyboard(1L);
        Cart cart = cartWith(keyboard, 13);
        when(userRepository.findByEmail("ana@example.com")).thenReturn(Optional.of(user));
        when(cartRepository.findWithItemsByUserId(7L)).thenReturn(Optional.of(cart));
        when(productRepository.findAllByIdForUpdate(List.of(1L))).thenReturn(List.of(keyboard));

        // Act + Assert
        assertThatThrownBy(() -> orderCommandService.place("ana@example.com"))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessage("Insufficient stock for product 'Mechanical Keyboard': requested 13, available 12");
        assertThat(keyboard.getStock()).isEqualTo(12);
        assertThat(cart.getItems()).hasSize(1);
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void updateStatusMovesNewOrderToPaid() {
        // Arrange
        when(orderRepository.findById(3L)).thenReturn(Optional.of(orderWith(OrderStatus.NEW, 1L, 2)));

        // Act
        OrderResponse order = orderCommandService.updateStatus(3L, OrderStatus.PAID);

        // Assert
        assertThat(order.status()).isEqualTo(OrderStatus.PAID);
    }

    @Test
    void updateStatusThrowsOnForbiddenTransition() {
        // Arrange
        when(orderRepository.findById(3L)).thenReturn(Optional.of(orderWith(OrderStatus.SHIPPED, 1L, 2)));

        // Act + Assert
        assertThatThrownBy(() -> orderCommandService.updateStatus(3L, OrderStatus.CANCELLED))
                .isInstanceOf(InvalidOrderStatusTransitionException.class)
                .hasMessage("Order 3 cannot move from SHIPPED to CANCELLED");
    }

    @Test
    void updateStatusThrowsWhenOrderIsMissing() {
        // Arrange
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> orderCommandService.updateStatus(99L, OrderStatus.PAID))
                .isInstanceOf(OrderNotFoundException.class);
    }

    @Test
    void cancelRestoresStockOfOrderedProducts() {
        // Arrange
        Product keyboard = ProductFixtures.keyboard(1L);
        when(orderRepository.findById(3L)).thenReturn(Optional.of(orderWith(OrderStatus.PAID, 1L, 2)));
        when(productRepository.findAllByIdForUpdate(List.of(1L))).thenReturn(List.of(keyboard));

        // Act
        OrderResponse order = orderCommandService.updateStatus(3L, OrderStatus.CANCELLED);

        // Assert
        assertThat(order.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(keyboard.getStock()).isEqualTo(14);
    }

    @Test
    void cancelSkipsItemsWhoseProductWasDeleted() {
        // Arrange
        when(orderRepository.findById(3L)).thenReturn(Optional.of(orderWith(OrderStatus.NEW, null, 2)));

        // Act
        OrderResponse order = orderCommandService.updateStatus(3L, OrderStatus.CANCELLED);

        // Assert
        assertThat(order.status()).isEqualTo(OrderStatus.CANCELLED);
        verify(productRepository, never()).findAllByIdForUpdate(any());
    }
}
