package ro.mycode.onlineshop.cart.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.mycode.onlineshop.cart.dto.CartResponse;
import ro.mycode.onlineshop.cart.mapper.CartMapper;
import ro.mycode.onlineshop.cart.repository.CartRepository;
import ro.mycode.onlineshop.users.model.CurrentUser;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CartQueryServiceImpl implements CartQueryService {

    private final CartRepository cartRepository;

    @Override
    public CartResponse getCart(CurrentUser user) {
        return cartRepository.findByCustomerId(user.id())
                .map(CartMapper::toResponse)
                .orElseGet(CartMapper::empty);
    }
}
