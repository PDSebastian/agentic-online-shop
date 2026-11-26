package ro.mycode.onlineshop.cart.mapper;

import java.math.BigDecimal;
import java.util.List;
import ro.mycode.onlineshop.cart.dto.CartItemResponse;
import ro.mycode.onlineshop.cart.dto.CartResponse;
import ro.mycode.onlineshop.cart.model.Cart;
import ro.mycode.onlineshop.cart.model.CartItem;

public final class CartMapper {

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);

    private CartMapper() {
    }

    public static CartResponse empty() {
        return new CartResponse(List.of(), ZERO);
    }

    public static CartResponse toResponse(Cart cart) {
        List<CartItemResponse> items = cart.getItems().stream()
                .map(CartMapper::toItemResponse)
                .toList();
        BigDecimal total = items.stream()
                .map(CartItemResponse::lineTotal)
                .reduce(ZERO, BigDecimal::add);
        return new CartResponse(items, total);
    }

    private static CartItemResponse toItemResponse(CartItem item) {
        BigDecimal unitPrice = item.getProduct().getPrice();
        BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(item.getQuantity()));
        return new CartItemResponse(
                item.getProduct().getId(),
                item.getProduct().getName(),
                unitPrice,
                item.getQuantity(),
                lineTotal);
    }
}
