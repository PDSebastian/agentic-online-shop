package ro.mycode.onlineshop.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import ro.mycode.onlineshop.support.JwtFixtures;

class KeycloakJwtAuthenticationConverterTest {

    private final KeycloakJwtAuthenticationConverter converter = new KeycloakJwtAuthenticationConverter();

    @Test
    void customerRoleGrantsOnlyCartAndOrderPermissions() {
        // Arrange
        Jwt jwt = JwtFixtures.jwt("sub-1", "ana@example.com", "Ana Pop", List.of("CUSTOMER", "offline_access"));

        // Act
        JwtAuthenticationToken authentication = (JwtAuthenticationToken) converter.convert(jwt);

        // Assert
        assertThat(authentication.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("CART_MANAGE", "ORDER_CREATE", "ORDER_READ_OWN");
        assertThat(authentication.getName()).isEqualTo("sub-1");
    }

    @Test
    void adminRoleGrantsEveryPermission() {
        // Arrange
        Jwt jwt = JwtFixtures.jwt("sub-2", "admin@example.com", "Admin", List.of("ADMIN"));

        // Act
        JwtAuthenticationToken authentication = (JwtAuthenticationToken) converter.convert(jwt);

        // Assert
        assertThat(authentication.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .contains("PRODUCT_WRITE", "CATEGORY_WRITE", "ORDER_READ_ALL", "ORDER_MANAGE", "CART_MANAGE");
    }

    @Test
    void tokenWithoutRealmAccessGrantsNothing() {
        // Arrange
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "RS256").subject("sub-3").build();

        // Act
        JwtAuthenticationToken authentication = (JwtAuthenticationToken) converter.convert(jwt);

        // Assert
        assertThat(authentication.getAuthorities()).isEmpty();
    }

    @Test
    void unknownRolesAreIgnored() {
        // Arrange
        Jwt jwt = JwtFixtures.jwt("sub-4", "x@example.com", "X", List.of("uma_authorization", "SOMETHING"));

        // Act
        JwtAuthenticationToken authentication = (JwtAuthenticationToken) converter.convert(jwt);

        // Assert
        assertThat(authentication.getAuthorities()).isEmpty();
    }
}
