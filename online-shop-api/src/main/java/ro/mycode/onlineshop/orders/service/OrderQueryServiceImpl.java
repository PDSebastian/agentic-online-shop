package ro.mycode.onlineshop.orders.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.mycode.onlineshop.orders.dto.OrderResponse;
import ro.mycode.onlineshop.orders.dto.OrderSearchRequest;
import ro.mycode.onlineshop.orders.exceptions.OrderNotFoundException;
import ro.mycode.onlineshop.orders.mapper.OrderMapper;
import ro.mycode.onlineshop.orders.repository.OrderRepository;
import ro.mycode.onlineshop.orders.repository.OrderSpecifications;
import ro.mycode.onlineshop.system.PageResponse;
import ro.mycode.onlineshop.users.exceptions.UserNotFoundException;
import ro.mycode.onlineshop.users.model.User;
import ro.mycode.onlineshop.users.repository.UserRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderQueryServiceImpl implements OrderQueryService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;

    @Override
    public List<OrderResponse> findAllByUser(String email) {
        User user = findUser(email);
        return orderRepository.findAllByUserIdOrderByCreatedAtDescIdDesc(user.getId()).stream()
                .map(OrderMapper::toResponse)
                .toList();
    }

    @Override
    public OrderResponse findByIdForUser(String email, Long id) {
        User user = findUser(email);
        return orderRepository.findByIdAndUserId(id, user.getId())
                .map(OrderMapper::toResponse)
                .orElseThrow(() -> new OrderNotFoundException(id));
    }

    @Override
    public PageResponse<OrderResponse> search(OrderSearchRequest request) {
        Sort sort = Sort.by(Sort.Direction.DESC, "createdAt", "id");
        Pageable pageable = PageRequest.of(request.page(), request.size(), sort);
        return PageResponse.from(orderRepository
                .findAll(OrderSpecifications.hasStatus(request.status()), pageable)
                .map(OrderMapper::toResponse));
    }

    private User findUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException(email));
    }
}
