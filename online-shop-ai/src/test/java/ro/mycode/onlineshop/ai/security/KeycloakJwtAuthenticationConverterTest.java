package ro.mycode.onlineshop.ai.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class KeycloakJwtAuthenticationConverterTest {

    private final KeycloakJwtAuthenticationConverter converter = new KeycloakJwtAuthenticationConverter("online-shop-mcp");

    @Test
    void realmRolesBecomeRoleAuthorities() {
        // Arrange
        Jwt jwt = jwtBuilder().claim("realm_access", Map.of("roles", List.of("CUSTOMER", "offline_access"))).build();

        // Act
        JwtAuthenticationToken authentication = (JwtAuthenticationToken) converter.convert(jwt);

        // Assert
        assertThat(authorities(authentication)).containsExactlyInAnyOrder("ROLE_CUSTOMER", "ROLE_offline_access");
        assertThat(authentication.getName()).isEqualTo("sub-1");
    }

    @Test
    void mcpClientRolesBecomePrefixedAuthorities() {
        // Arrange
        Jwt jwt = jwtBuilder()
                .claim("resource_access", Map.of("online-shop-mcp", Map.of("roles", List.of("products.search", "orders.read-own"))))
                .build();

        // Act
        JwtAuthenticationToken authentication = (JwtAuthenticationToken) converter.convert(jwt);

        // Assert
        assertThat(authorities(authentication)).containsExactlyInAnyOrder("MCP_products.search", "MCP_orders.read-own");
    }

    @Test
    void rolesOfOtherClientsGrantNothing() {
        // Arrange
        Jwt jwt = jwtBuilder()
                .claim("resource_access", Map.of("account", Map.of("roles", List.of("manage-account"))))
                .build();

        // Act
        JwtAuthenticationToken authentication = (JwtAuthenticationToken) converter.convert(jwt);

        // Assert
        assertThat(authorities(authentication)).isEmpty();
    }

    @Test
    void realmAndMcpRolesAreCombined() {
        // Arrange
        Jwt jwt = jwtBuilder()
                .claim("realm_access", Map.of("roles", List.of("ADMIN")))
                .claim("resource_access", Map.of("online-shop-mcp", Map.of("roles", List.of("orders.read"))))
                .build();

        // Act
        JwtAuthenticationToken authentication = (JwtAuthenticationToken) converter.convert(jwt);

        // Assert
        assertThat(authorities(authentication)).containsExactlyInAnyOrder("ROLE_ADMIN", "MCP_orders.read");
    }

    @Test
    void tokenWithoutRoleClaimsGrantsNothing() {
        // Arrange
        Jwt jwt = jwtBuilder().build();

        // Act
        JwtAuthenticationToken authentication = (JwtAuthenticationToken) converter.convert(jwt);

        // Assert
        assertThat(authorities(authentication)).isEmpty();
    }

    private Jwt.Builder jwtBuilder() {
        return Jwt.withTokenValue("token").header("alg", "RS256").subject("sub-1");
    }

    private List<String> authorities(JwtAuthenticationToken authentication) {
        return authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
    }
}
