package ro.mycode.onlineshop.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import java.util.List;
import org.junit.jupiter.api.Test;
import ro.mycode.onlineshop.users.model.Role;
import ro.mycode.onlineshop.users.model.User;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-with-at-least-32-chars";

    private final JwtService jwtService = new JwtService(new JwtProperties(SECRET, 60));

    private User customer() {
        return User.builder().id(1L).email("ana@example.com").fullName("Ana").role(Role.CUSTOMER).build();
    }

    @Test
    void generatedTokenCarriesSubjectRoleAndAuthorities() {
        // Arrange
        String token = jwtService.generateToken(customer());

        // Act
        Claims claims = jwtService.parse(token);

        // Assert
        assertThat(claims.getSubject()).isEqualTo("ana@example.com");
        assertThat(claims.get("role", String.class)).isEqualTo("CUSTOMER");
        assertThat(claims.get("authorities", List.class))
                .containsExactlyInAnyOrder("CART_MANAGE", "ORDER_CREATE", "ORDER_READ_OWN");
        assertThat(claims.getExpiration()).isAfter(claims.getIssuedAt());
    }

    @Test
    void parseRejectsTokenSignedWithAnotherSecret() {
        // Arrange
        JwtService other = new JwtService(new JwtProperties("another-secret-with-at-least-32-chars!", 60));
        String token = other.generateToken(customer());

        // Act + Assert
        assertThatThrownBy(() -> jwtService.parse(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void parseRejectsExpiredToken() {
        // Arrange
        JwtService shortLived = new JwtService(new JwtProperties(SECRET, -1));
        String token = shortLived.generateToken(customer());

        // Act + Assert
        assertThatThrownBy(() -> jwtService.parse(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void constructorRejectsSecretShorterThan32Bytes() {
        // Act + Assert
        assertThatThrownBy(() -> new JwtService(new JwtProperties("too-short", 60)))
                .isInstanceOf(JwtException.class);
    }
}
