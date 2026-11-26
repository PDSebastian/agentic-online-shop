package ro.mycode.onlineshop.ai.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

public final class JwtTestTokens {

    public static final String SECRET = "test-secret-with-at-least-32-characters!";

    private JwtTestTokens() {
    }

    public static String token(String email, String role, List<String> authorities) {
        return Jwts.builder()
                .subject(email)
                .claim("role", role)
                .claim("authorities", authorities)
                .expiration(new Date(System.currentTimeMillis() + 3_600_000))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }

    public static String customer() {
        return token("ana@example.com", "CUSTOMER", List.of("CART_MANAGE", "ORDER_CREATE", "ORDER_READ_OWN"));
    }
}
