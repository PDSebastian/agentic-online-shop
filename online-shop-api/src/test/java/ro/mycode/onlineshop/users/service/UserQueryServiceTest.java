package ro.mycode.onlineshop.users.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ro.mycode.onlineshop.users.dto.UserResponse;
import ro.mycode.onlineshop.users.exceptions.UserNotFoundException;
import ro.mycode.onlineshop.users.model.Role;
import ro.mycode.onlineshop.users.model.User;
import ro.mycode.onlineshop.users.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class UserQueryServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserQueryServiceImpl userQueryService;

    @Test
    void findByEmailReturnsUserWithAuthorities() {
        // Arrange
        User user = User.builder().id(1L).email("ana@example.com").fullName("Ana Pop").role(Role.CUSTOMER).build();
        when(userRepository.findByEmail("ana@example.com")).thenReturn(Optional.of(user));

        // Act
        UserResponse response = userQueryService.findByEmail("ana@example.com");

        // Assert
        assertThat(response.fullName()).isEqualTo("Ana Pop");
        assertThat(response.authorities()).containsExactlyInAnyOrder("CART_MANAGE", "ORDER_CREATE", "ORDER_READ_OWN");
    }

    @Test
    void findByEmailThrowsWhenUserIsMissing() {
        // Arrange
        when(userRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> userQueryService.findByEmail("nobody@example.com"))
                .isInstanceOf(UserNotFoundException.class);
    }
}
