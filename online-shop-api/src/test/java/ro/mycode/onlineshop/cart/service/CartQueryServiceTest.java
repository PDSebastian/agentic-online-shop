package ro.mycode.onlineshop.cart.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ro.mycode.onlineshop.cart.dto.CartResponse;
import ro.mycode.onlineshop.cart.model.Cart;
import ro.mycode.onlineshop.cart.model.CartItem;
import ro.mycode.onlineshop.cart.repository.CartRepository;
import ro.mycode.onlineshop.products.ProductFixtures;
import ro.mycode.onlineshop.users.model.Role;
import ro.mycode.onlineshop.users.model.User;
import ro.mycode.onlineshop.users.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class CartQueryServiceTest {

    @Mock
    private CartRepository cartRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CartQueryServiceImpl cartQueryService;

    private final User user = User.builder().id(7L).email("ana@example.com").role(Role.CUSTOMER).build();

    @Test
    void getCartReturnsEmptyCartWhenUserHasNone() {
        // Arrange
        when(userRepository.findByEmail("ana@example.com")).thenReturn(Optional.of(user));
        when(cartRepository.findByUserId(7L)).thenReturn(Optional.empty());

        // Act
        CartResponse cart = cartQueryService.getCart("ana@example.com");

        // Assert
        assertThat(cart.items()).isEmpty();
        assertThat(cart.total()).isEqualByComparingTo("0.00");
    }

    @Test
    void getCartReturnsItemsWithLineTotalsAndTotal() {
        // Arrange
        Cart cart = Cart.builder().id(1L).user(user).items(new ArrayList<>()).build();
        cart.getItems().add(CartItem.builder().cart(cart).product(ProductFixtures.keyboard(1L)).quantity(2).build());
        cart.getItems().add(CartItem.builder().cart(cart).product(ProductFixtures.mouse(2L)).quantity(1).build());
        when(userRepository.findByEmail("ana@example.com")).thenReturn(Optional.of(user));
        when(cartRepository.findByUserId(7L)).thenReturn(Optional.of(cart));

        // Act
        CartResponse response = cartQueryService.getCart("ana@example.com");

        // Assert
        assertThat(response.items()).hasSize(2);
        assertThat(response.items().getFirst().lineTotal()).isEqualByComparingTo("699.80");
        assertThat(response.total()).isEqualByComparingTo("828.80");
    }
}
