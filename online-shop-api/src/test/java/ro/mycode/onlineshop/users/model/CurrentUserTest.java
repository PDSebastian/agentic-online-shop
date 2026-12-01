package ro.mycode.onlineshop.users.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import ro.mycode.onlineshop.support.JwtFixtures;

class CurrentUserTest {

    @Test
    void fromTokenReadsSubEmailAndName() {
        // Act
        CurrentUser user = CurrentUser.from(JwtFixtures.jwt("sub-1", "ana@example.com", "Ana Pop", List.of()));

        // Assert
        assertThat(user).isEqualTo(new CurrentUser("sub-1", "ana@example.com", "Ana Pop"));
    }

    @Test
    void fromTokenWithoutNameFallsBackToEmail() {
        // Arrange
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "RS256").subject("sub-2").claim("email", "bob@example.com").build();

        // Act
        CurrentUser user = CurrentUser.from(jwt);

        // Assert
        assertThat(user.fullName()).isEqualTo("bob@example.com");
    }
}
