package ro.mycode.onlineshop.cart.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.mycode.onlineshop.cart.dto.AddCartItemRequest;
import ro.mycode.onlineshop.cart.dto.CartResponse;
import ro.mycode.onlineshop.cart.dto.UpdateCartItemRequest;
import ro.mycode.onlineshop.cart.exceptions.CartItemNotFoundException;
import ro.mycode.onlineshop.cart.mapper.CartMapper;
import ro.mycode.onlineshop.cart.model.Cart;
import ro.mycode.onlineshop.cart.model.CartItem;
import ro.mycode.onlineshop.cart.repository.CartRepository;
import ro.mycode.onlineshop.products.exceptions.ProductNotFoundException;
import ro.mycode.onlineshop.products.model.Product;
import ro.mycode.onlineshop.products.repository.ProductRepository;
import ro.mycode.onlineshop.users.model.CurrentUser;

@Service
@RequiredArgsConstructor
@Transactional
public class CartCommandServiceImpl implements CartCommandService {

    private final CartRepository cartRepository;
    private final ProductRepository productRepository;

    @Override
    public CartResponse addItem(CurrentUser user, AddCartItemRequest request) {
        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new ProductNotFoundException(request.productId()));
        Cart cart = cartRepository.findByCustomerId(user.id())
                .orElseGet(() -> cartRepository.save(Cart.builder().customerId(user.id()).build()));
        cart.getItems().stream()
                .filter(item -> item.getProduct().getId().equals(product.getId()))
                .findFirst()
                .ifPresentOrElse(
                        item -> item.setQuantity(item.getQuantity() + request.quantity()),
                        () -> cart.getItems().add(CartItem.builder()
                                .cart(cart)
                                .product(product)
                                .quantity(request.quantity())
                                .build()));
        return CartMapper.toResponse(cart);
    }

    @Override
    public CartResponse updateItem(CurrentUser user, Long productId, UpdateCartItemRequest request) {
        Cart cart = findCart(user, productId);
        CartItem item = findItem(cart, productId);
        item.setQuantity(request.quantity());
        return CartMapper.toResponse(cart);
    }

    @Override
    public void removeItem(CurrentUser user, Long productId) {
        Cart cart = findCart(user, productId);
        CartItem item = findItem(cart, productId);
        cart.getItems().remove(item);
    }

    private Cart findCart(CurrentUser user, Long productId) {
        return cartRepository.findByCustomerId(user.id())
                .orElseThrow(() -> new CartItemNotFoundException(productId));
    }

    private CartItem findItem(Cart cart, Long productId) {
        return cart.getItems().stream()
                .filter(item -> item.getProduct().getId().equals(productId))
                .findFirst()
                .orElseThrow(() -> new CartItemNotFoundException(productId));
    }
}
