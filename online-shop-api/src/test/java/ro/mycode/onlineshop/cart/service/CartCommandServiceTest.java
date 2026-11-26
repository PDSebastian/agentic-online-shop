package ro.mycode.onlineshop.cart.service;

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
import ro.mycode.onlineshop.cart.dto.AddCartItemRequest;
import ro.mycode.onlineshop.cart.dto.CartResponse;
import ro.mycode.onlineshop.cart.dto.UpdateCartItemRequest;
import ro.mycode.onlineshop.cart.exceptions.CartItemNotFoundException;
import ro.mycode.onlineshop.cart.model.Cart;
import ro.mycode.onlineshop.cart.model.CartItem;
import ro.mycode.onlineshop.cart.repository.CartRepository;
import ro.mycode.onlineshop.products.ProductFixtures;
import ro.mycode.onlineshop.products.exceptions.ProductNotFoundException;
import ro.mycode.onlineshop.products.repository.ProductRepository;
import ro.mycode.onlineshop.users.model.Role;
import ro.mycode.onlineshop.users.model.User;
import ro.mycode.onlineshop.users.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class CartCommandServiceTest {

    @Mock
    private CartRepository cartRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CartCommandServiceImpl cartCommandService;

    private final User user = User.builder().id(7L).email("ana@example.com").role(Role.CUSTOMER).build();

    private Cart cartWithKeyboard(int quantity) {
        Cart cart = Cart.builder().id(1L).user(user).items(new ArrayList<>()).build();
        cart.getItems().add(CartItem.builder().cart(cart).product(ProductFixtures.keyboard(1L)).quantity(quantity).build());
        return cart;
    }

    @Test
    void addItemCreatesCartWhenUserHasNone() {
        // Arrange
        when(userRepository.findByEmail("ana@example.com")).thenReturn(Optional.of(user));
        when(productRepository.findById(1L)).thenReturn(Optional.of(ProductFixtures.keyboard(1L)));
        when(cartRepository.findByUserId(7L)).thenReturn(Optional.empty());
        when(cartRepository.save(any(Cart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        CartResponse cart = cartCommandService.addItem("ana@example.com", new AddCartItemRequest(1L, 2));

        // Assert
        assertThat(cart.items()).hasSize(1);
        assertThat(cart.items().getFirst().quantity()).isEqualTo(2);
        assertThat(cart.total()).isEqualByComparingTo("699.80");
    }

    @Test
    void addItemSumsQuantityWhenProductIsAlreadyInCart() {
        // Arrange
        when(userRepository.findByEmail("ana@example.com")).thenReturn(Optional.of(user));
        when(productRepository.findById(1L)).thenReturn(Optional.of(ProductFixtures.keyboard(1L)));
        when(cartRepository.findByUserId(7L)).thenReturn(Optional.of(cartWithKeyboard(2)));

        // Act
        CartResponse cart = cartCommandService.addItem("ana@example.com", new AddCartItemRequest(1L, 3));

        // Assert
        assertThat(cart.items()).hasSize(1);
        assertThat(cart.items().getFirst().quantity()).isEqualTo(5);
    }

    @Test
    void addItemThrowsWhenProductIsMissing() {
        // Arrange
        when(userRepository.findByEmail("ana@example.com")).thenReturn(Optional.of(user));
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> cartCommandService.addItem("ana@example.com", new AddCartItemRequest(99L, 1)))
                .isInstanceOf(ProductNotFoundException.class);
        verify(cartRepository, never()).save(any(Cart.class));
    }

    @Test
    void updateItemReplacesQuantity() {
        // Arrange
        when(userRepository.findByEmail("ana@example.com")).thenReturn(Optional.of(user));
        when(cartRepository.findByUserId(7L)).thenReturn(Optional.of(cartWithKeyboard(2)));

        // Act
        CartResponse cart = cartCommandService.updateItem("ana@example.com", 1L, new UpdateCartItemRequest(9));

        // Assert
        assertThat(cart.items().getFirst().quantity()).isEqualTo(9);
        assertThat(cart.items().getFirst().lineTotal()).isEqualByComparingTo(new BigDecimal("3149.10"));
    }

    @Test
    void updateItemThrowsWhenProductIsNotInCart() {
        // Arrange
        when(userRepository.findByEmail("ana@example.com")).thenReturn(Optional.of(user));
        when(cartRepository.findByUserId(7L)).thenReturn(Optional.of(cartWithKeyboard(2)));

        // Act + Assert
        assertThatThrownBy(() -> cartCommandService.updateItem("ana@example.com", 5L, new UpdateCartItemRequest(1)))
                .isInstanceOf(CartItemNotFoundException.class)
                .hasMessage("Product with id 5 is not in the cart");
    }

    @Test
    void removeItemDropsItFromCart() {
        // Arrange
        Cart cart = cartWithKeyboard(2);
        when(userRepository.findByEmail("ana@example.com")).thenReturn(Optional.of(user));
        when(cartRepository.findByUserId(7L)).thenReturn(Optional.of(cart));

        // Act
        cartCommandService.removeItem("ana@example.com", 1L);

        // Assert
        assertThat(cart.getItems()).isEmpty();
    }

    @Test
    void removeItemThrowsWhenUserHasNoCart() {
        // Arrange
        when(userRepository.findByEmail("ana@example.com")).thenReturn(Optional.of(user));
        when(cartRepository.findByUserId(7L)).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> cartCommandService.removeItem("ana@example.com", 1L))
                .isInstanceOf(CartItemNotFoundException.class);
    }
}
