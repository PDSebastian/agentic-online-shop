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
import ro.mycode.onlineshop.users.model.CurrentUser;

@ExtendWith(MockitoExtension.class)
class CartQueryServiceTest {

    @Mock
    private CartRepository cartRepository;

    @InjectMocks
    private CartQueryServiceImpl cartQueryService;

    private final CurrentUser user = new CurrentUser("sub-ana", "ana@example.com", "Ana Pop");

    @Test
    void getCartReturnsEmptyCartWhenUserHasNone() {
        // Arrange
        when(cartRepository.findByCustomerId("sub-ana")).thenReturn(Optional.empty());

        // Act
        CartResponse cart = cartQueryService.getCart(user);

        // Assert
        assertThat(cart.items()).isEmpty();
        assertThat(cart.total()).isEqualByComparingTo("0.00");
    }

    @Test
    void getCartReturnsItemsWithLineTotalsAndTotal() {
        // Arrange
        Cart cart = Cart.builder().id(1L).customerId(user.id()).items(new ArrayList<>()).build();
        cart.getItems().add(CartItem.builder().cart(cart).product(ProductFixtures.keyboard(1L)).quantity(2).build());
        cart.getItems().add(CartItem.builder().cart(cart).product(ProductFixtures.mouse(2L)).quantity(1).build());
        when(cartRepository.findByCustomerId("sub-ana")).thenReturn(Optional.of(cart));

        // Act
        CartResponse response = cartQueryService.getCart(user);

        // Assert
        assertThat(response.items()).hasSize(2);
        assertThat(response.items().getFirst().lineTotal()).isEqualByComparingTo("699.80");
        assertThat(response.total()).isEqualByComparingTo("828.80");
    }
}
