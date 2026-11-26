package ro.mycode.onlineshop.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import ro.mycode.onlineshop.auth.dto.AuthResponse;
import ro.mycode.onlineshop.auth.dto.LoginRequest;
import ro.mycode.onlineshop.auth.dto.RegisterRequest;
import ro.mycode.onlineshop.auth.exceptions.EmailAlreadyUsedException;
import ro.mycode.onlineshop.auth.exceptions.InvalidCredentialsException;
import ro.mycode.onlineshop.security.JwtService;
import ro.mycode.onlineshop.users.model.Role;
import ro.mycode.onlineshop.users.model.User;
import ro.mycode.onlineshop.users.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthServiceImpl authService;

    private User storedUser() {
        return User.builder().id(1L).email("ana@example.com").passwordHash("hashed")
                .fullName("Ana Pop").role(Role.CUSTOMER).build();
    }

    @Test
    void registerCreatesCustomerWithEncodedPasswordAndReturnsToken() {
        // Arrange
        when(userRepository.existsByEmail("ana@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password-123")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenReturn(storedUser());
        when(jwtService.generateToken(any(User.class))).thenReturn("jwt-token");

        // Act
        AuthResponse response = authService.register(new RegisterRequest(" Ana@Example.com ", "password-123", "Ana Pop"));

        // Assert
        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("ana@example.com");
        assertThat(saved.getValue().getPasswordHash()).isEqualTo("hashed");
        assertThat(saved.getValue().getRole()).isEqualTo(Role.CUSTOMER);
        assertThat(response.token()).isEqualTo("jwt-token");
        assertThat(response.user().role()).isEqualTo(Role.CUSTOMER);
    }

    @Test
    void registerThrowsWhenEmailIsAlreadyUsed() {
        // Arrange
        when(userRepository.existsByEmail("ana@example.com")).thenReturn(true);

        // Act + Assert
        assertThatThrownBy(() -> authService.register(new RegisterRequest("ana@example.com", "password-123", "Ana Pop")))
                .isInstanceOf(EmailAlreadyUsedException.class)
                .hasMessage("Email 'ana@example.com' is already registered");
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void loginReturnsTokenWhenCredentialsMatch() {
        // Arrange
        when(userRepository.findByEmail("ana@example.com")).thenReturn(Optional.of(storedUser()));
        when(passwordEncoder.matches("password-123", "hashed")).thenReturn(true);
        when(jwtService.generateToken(any(User.class))).thenReturn("jwt-token");

        // Act
        AuthResponse response = authService.login(new LoginRequest("ana@example.com", "password-123"));

        // Assert
        assertThat(response.token()).isEqualTo("jwt-token");
        assertThat(response.user().email()).isEqualTo("ana@example.com");
    }

    @Test
    void loginThrowsWhenPasswordIsWrong() {
        // Arrange
        when(userRepository.findByEmail("ana@example.com")).thenReturn(Optional.of(storedUser()));
        when(passwordEncoder.matches("wrong-password", "hashed")).thenReturn(false);

        // Act + Assert
        assertThatThrownBy(() -> authService.login(new LoginRequest("ana@example.com", "wrong-password")))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid email or password");
    }

    @Test
    void loginThrowsWhenEmailIsUnknown() {
        // Arrange
        when(userRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> authService.login(new LoginRequest("nobody@example.com", "password-123")))
                .isInstanceOf(InvalidCredentialsException.class);
    }
}
