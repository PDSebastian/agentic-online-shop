package ro.mycode.onlineshop.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ro.mycode.onlineshop.TestcontainersConfiguration;
import ro.mycode.onlineshop.support.AuthSupport;
import ro.mycode.onlineshop.support.KeycloakTestContainer;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SecurityIT {

    @Autowired
    private MockMvc mockMvc;

    private final AuthSupport auth = new AuthSupport();

    private String forgedToken(String issuer) throws Exception {
        RSAKey strangerKey = new RSAKeyGenerator(2048).keyID("stranger").generate();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(issuer)
                .subject("sub-forged")
                .claim("email", "forged@example.com")
                .claim("name", "Forged")
                .claim("realm_access", Map.of("roles", List.of("ADMIN")))
                .expirationTime(new Date(System.currentTimeMillis() + 300_000))
                .build();
        SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("stranger").build(), claims);
        jwt.sign(new RSASSASigner(strangerKey));
        return jwt.serialize();
    }

    @Test
    void meReturnsCustomerFromRealToken() throws Exception {
        // Arrange
        String token = auth.customerToken();

        // Act + Assert
        mockMvc.perform(get("/api/users/me").header("Authorization", AuthSupport.bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(Matchers.matchesPattern("[0-9a-f-]{36}")))
                .andExpect(jsonPath("$.email").value(AuthSupport.CUSTOMER_EMAIL))
                .andExpect(jsonPath("$.fullName").value("Ana Pop"))
                .andExpect(jsonPath("$.roles").value(Matchers.contains("CUSTOMER")))
                .andExpect(jsonPath("$.authorities").value(
                        Matchers.containsInAnyOrder("CART_MANAGE", "ORDER_CREATE", "ORDER_READ_OWN")));
    }

    @Test
    void meAcceptsATokenRequestedWithTheMcpScope() throws Exception {
        // Arrange
        String token = auth.token(AuthSupport.CUSTOMER_EMAIL, AuthSupport.PASSWORD, "mcp");

        // Act + Assert
        mockMvc.perform(get("/api/users/me").header("Authorization", AuthSupport.bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(AuthSupport.CUSTOMER_EMAIL))
                .andExpect(jsonPath("$.roles").value(Matchers.contains("CUSTOMER")))
                .andExpect(jsonPath("$.authorities").value(
                        Matchers.containsInAnyOrder("CART_MANAGE", "ORDER_CREATE", "ORDER_READ_OWN")));
    }

    @Test
    void meReturnsAdminWithAdminPermissions() throws Exception {
        // Arrange
        String token = auth.adminToken();

        // Act + Assert
        mockMvc.perform(get("/api/users/me").header("Authorization", AuthSupport.bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles").value(Matchers.hasItem("ADMIN")))
                .andExpect(jsonPath("$.authorities").value(Matchers.hasItems("PRODUCT_WRITE", "ORDER_MANAGE")));
    }

    @Test
    void meReturns401WithoutToken() throws Exception {
        // Act + Assert
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.detail").value("Authentication is required to access this resource"));
    }

    @Test
    void meReturns401ForGarbageToken() throws Exception {
        // Act + Assert
        mockMvc.perform(get("/api/users/me").header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void meReturns401ForTokenSignedWithAnotherKey() throws Exception {
        // Arrange
        String token = forgedToken(KeycloakTestContainer.issuerUri());

        // Act + Assert
        mockMvc.perform(get("/api/users/me").header("Authorization", AuthSupport.bearer(token)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void customerTokenIsForbiddenOnWrites() throws Exception {
        // Act + Assert
        mockMvc.perform(post("/api/categories").header("Authorization", AuthSupport.bearer(auth.customerToken()))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Audio\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void registerRouteNoLongerExists() throws Exception {
        // Act + Assert
        mockMvc.perform(post("/api/auth/register").header("Authorization", AuthSupport.bearer(auth.customerToken()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"x@example.com\", \"password\": \"password-123\", \"fullName\": \"X\"}"))
                .andExpect(status().isNotFound());
    }
}
