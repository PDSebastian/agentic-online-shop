package ro.mycode.onlineshop.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import ro.mycode.onlineshop.users.model.Role;
import ro.mycode.onlineshop.users.model.User;
import ro.mycode.onlineshop.users.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AdminSeederTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private AdminSeeder seeder() {
        return new AdminSeeder(new AdminProperties("Admin@Shop.local", "secret-password"), userRepository, passwordEncoder);
    }

    @Test
    void createsAdminWhenMissing() {
        // Arrange
        when(userRepository.existsByEmail("admin@shop.local")).thenReturn(false);
        when(passwordEncoder.encode("secret-password")).thenReturn("hashed");

        // Act
        seeder().run(null);

        // Assert
        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("admin@shop.local");
        assertThat(saved.getValue().getPasswordHash()).isEqualTo("hashed");
        assertThat(saved.getValue().getRole()).isEqualTo(Role.ADMIN);
    }

    @Test
    void doesNothingWhenAdminAlreadyExists() {
        // Arrange
        when(userRepository.existsByEmail("admin@shop.local")).thenReturn(true);

        // Act
        seeder().run(null);

        // Assert
        verify(userRepository, never()).save(any(User.class));
    }
}
