package ro.mycode.onlineshop.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ro.mycode.onlineshop.TestcontainersConfiguration;
import ro.mycode.onlineshop.support.AuthSupport;
import ro.mycode.onlineshop.users.model.User;
import ro.mycode.onlineshop.users.repository.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AuthIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    private AuthSupport auth;

    private String email;

    @BeforeEach
    void setUp() {
        auth = new AuthSupport(mockMvc);
        email = "user-" + UUID.randomUUID() + "@example.com";
    }

    private String registerJson(String address, String extra) {
        return """
                {"email": "%s", "password": "password-123", "fullName": "Ana Pop"%s}
                """.formatted(address, extra);
    }

    @Test
    void registerCreatesCustomerWithHashedPasswordAndIgnoresRoleFromRequest() throws Exception {
        // Act
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson(email, ", \"role\": \"ADMIN\"")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.user.authorities").value(
                        org.hamcrest.Matchers.not(org.hamcrest.Matchers.hasItem("PRODUCT_WRITE"))));

        // Assert
        User saved = userRepository.findByEmail(email).orElseThrow();
        assertThat(saved.getPasswordHash()).startsWith("$2").isNotEqualTo("password-123");
    }

    @Test
    void registerReturns409WhenEmailIsAlreadyUsed() throws Exception {
        // Arrange
        auth.registerCustomer(email);

        // Act + Assert
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson(email, "")))
                .andExpect(status().isConflict());
    }

    @Test
    void registerReturns400WhenPasswordIsTooShort() throws Exception {
        // Act + Assert
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"" + email + "\", \"password\": \"short\", \"fullName\": \"Ana\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void loginReturnsTokenWithContractClaims() throws Exception {
        // Arrange
        auth.registerCustomer(email);

        // Act
        String response = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"" + email + "\", \"password\": \"" + AuthSupport.CUSTOMER_PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // Assert
        String token = JsonPath.read(response, "$.token");
        String payload = new String(Base64.getUrlDecoder().decode(token.split("\\.")[1]));
        assertThat((String) JsonPath.read(payload, "$.sub")).isEqualTo(email);
        assertThat((String) JsonPath.read(payload, "$.role")).isEqualTo("CUSTOMER");
        assertThat((List<String>) JsonPath.read(payload, "$.authorities"))
                .containsExactlyInAnyOrder("CART_MANAGE", "ORDER_CREATE", "ORDER_READ_OWN");
    }

    @Test
    void loginReturns401WhenPasswordIsWrong() throws Exception {
        // Arrange
        auth.registerCustomer(email);

        // Act + Assert
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"" + email + "\", \"password\": \"wrong-password\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid email or password"));
    }

    @Test
    void meReturnsCurrentUserForValidToken() throws Exception {
        // Arrange
        String token = auth.registerCustomer(email);

        // Act + Assert
        mockMvc.perform(get("/api/users/me").header("Authorization", AuthSupport.bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }

    @Test
    void meReturns401WithoutToken() throws Exception {
        // Act + Assert
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void meReturns401ForGarbageToken() throws Exception {
        // Act + Assert
        mockMvc.perform(get("/api/users/me").header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void seededAdminCanLoginAndHasAdminPermissions() throws Exception {
        // Arrange
        String token = auth.adminToken();

        // Act + Assert
        mockMvc.perform(get("/api/users/me").header("Authorization", AuthSupport.bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.authorities").value(org.hamcrest.Matchers.hasItem("PRODUCT_WRITE")));
    }
}
