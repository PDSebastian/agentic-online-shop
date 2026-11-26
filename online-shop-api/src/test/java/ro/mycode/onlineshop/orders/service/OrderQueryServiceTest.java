package ro.mycode.onlineshop.orders.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import ro.mycode.onlineshop.orders.dto.OrderResponse;
import ro.mycode.onlineshop.orders.dto.OrderSearchRequest;
import ro.mycode.onlineshop.orders.exceptions.OrderNotFoundException;
import ro.mycode.onlineshop.orders.model.Order;
import ro.mycode.onlineshop.orders.model.OrderStatus;
import ro.mycode.onlineshop.orders.repository.OrderRepository;
import ro.mycode.onlineshop.system.PageResponse;
import ro.mycode.onlineshop.users.model.Role;
import ro.mycode.onlineshop.users.model.User;
import ro.mycode.onlineshop.users.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class OrderQueryServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private OrderQueryServiceImpl orderQueryService;

    private final User user = User.builder().id(7L).email("ana@example.com").role(Role.CUSTOMER).build();

    private Order order(Long id) {
        return Order.builder().id(id).user(user).status(OrderStatus.NEW).total(new BigDecimal("10.00"))
                .items(new ArrayList<>()).build();
    }

    @Test
    void findAllByUserReturnsRepositoryOrder() {
        // Arrange
        when(userRepository.findByEmail("ana@example.com")).thenReturn(Optional.of(user));
        when(orderRepository.findAllByUserIdOrderByCreatedAtDescIdDesc(7L)).thenReturn(List.of(order(2L), order(1L)));

        // Act
        List<OrderResponse> orders = orderQueryService.findAllByUser("ana@example.com");

        // Assert
        assertThat(orders).extracting(OrderResponse::id).containsExactly(2L, 1L);
    }

    @Test
    void findByIdForUserThrowsWhenOrderBelongsToSomeoneElse() {
        // Arrange
        when(userRepository.findByEmail("ana@example.com")).thenReturn(Optional.of(user));
        when(orderRepository.findByIdAndUserId(5L, 7L)).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> orderQueryService.findByIdForUser("ana@example.com", 5L))
                .isInstanceOf(OrderNotFoundException.class)
                .hasMessage("Order with id 5 was not found");
    }

    @Test
    void searchBuildsNewestFirstPageable() {
        // Arrange
        when(orderRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(order(1L)), PageRequest.of(2, 5), 11));

        // Act
        PageResponse<OrderResponse> page = orderQueryService.search(new OrderSearchRequest(OrderStatus.NEW, 2, 5));

        // Assert
        assertThat(page.content()).hasSize(1);
        assertThat(page.totalElements()).isEqualTo(11);
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(orderRepository).findAll(any(Specification.class), pageable.capture());
        assertThat(pageable.getValue().getPageNumber()).isEqualTo(2);
        assertThat(pageable.getValue().getPageSize()).isEqualTo(5);
        assertThat(pageable.getValue().getSort().getOrderFor("createdAt").isDescending()).isTrue();
    }
}
