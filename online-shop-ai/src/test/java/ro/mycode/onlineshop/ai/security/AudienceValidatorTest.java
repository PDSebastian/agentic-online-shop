package ro.mycode.onlineshop.ai.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

class AudienceValidatorTest {

    private final AudienceValidator validator = new AudienceValidator("online-shop-mcp");

    @Test
    void acceptsATokenWhoseAudienceListContainsTheResource() {
        // Arrange
        Jwt jwt = jwtBuilder().audience(List.of("account", "online-shop-mcp")).build();

        // Act
        OAuth2TokenValidatorResult result = validator.validate(jwt);

        // Assert
        assertThat(result.hasErrors()).isFalse();
    }

    @Test
    void refusesATokenForAnotherAudience() {
        // Arrange
        Jwt jwt = jwtBuilder().audience(List.of("account")).build();

        // Act
        OAuth2TokenValidatorResult result = validator.validate(jwt);

        // Assert
        assertThat(result.getErrors()).singleElement()
                .satisfies(error -> {
                    assertThat(error.getErrorCode()).isEqualTo("invalid_token");
                    assertThat(error.getDescription()).isEqualTo("The token audience does not include online-shop-mcp");
                });
    }

    @Test
    void refusesATokenWithoutAudience() {
        // Arrange
        Jwt jwt = jwtBuilder().build();

        // Act
        OAuth2TokenValidatorResult result = validator.validate(jwt);

        // Assert
        assertThat(result.hasErrors()).isTrue();
    }

    private Jwt.Builder jwtBuilder() {
        return Jwt.withTokenValue("token").header("alg", "RS256").subject("sub-1");
    }
}
