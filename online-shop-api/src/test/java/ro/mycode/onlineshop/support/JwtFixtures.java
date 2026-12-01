package ro.mycode.onlineshop.support;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import ro.mycode.onlineshop.security.KeycloakJwtAuthenticationConverter;

public final class JwtFixtures {

    private JwtFixtures() {
    }

    public static Jwt jwt(String subject, String email, String name, List<String> roles) {
        return Jwt.withTokenValue("token-" + subject)
                .header("alg", "RS256")
                .subject(subject)
                .claim("email", email)
                .claim("name", name)
                .claim("realm_access", Map.of("roles", roles))
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
    }

    public static JwtAuthenticationToken customer() {
        return (JwtAuthenticationToken) new KeycloakJwtAuthenticationConverter()
                .convert(jwt("sub-ana", "ana@example.com", "Ana Pop", List.of("CUSTOMER", "offline_access")));
    }

    public static JwtAuthenticationToken admin() {
        return (JwtAuthenticationToken) new KeycloakJwtAuthenticationConverter()
                .convert(jwt("sub-admin", "admin@example.com", "Admin Test", List.of("CUSTOMER", "ADMIN")));
    }
}
