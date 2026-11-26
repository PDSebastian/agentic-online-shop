package ro.mycode.onlineshop.ai.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import javax.crypto.SecretKey;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;
import ro.mycode.onlineshop.ai.system.AppProperties;

@Service
public class JwtService {

    private final SecretKey key;

    public JwtService(AppProperties properties) {
        this.key = Keys.hmacShaKeyFor(properties.jwt().secret().getBytes(StandardCharsets.UTF_8));
    }

    public Optional<Authentication> authenticate(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            List<?> raw = claims.get("authorities", List.class);
            List<SimpleGrantedAuthority> authorities = raw == null
                    ? List.of()
                    : raw.stream().map(value -> new SimpleGrantedAuthority(String.valueOf(value))).toList();
            return Optional.of(new UsernamePasswordAuthenticationToken(claims.getSubject(), token, authorities));
        } catch (JwtException | IllegalArgumentException exception) {
            return Optional.empty();
        }
    }
}
