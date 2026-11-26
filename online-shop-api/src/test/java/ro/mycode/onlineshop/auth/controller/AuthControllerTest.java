package ro.mycode.onlineshop.auth.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ro.mycode.onlineshop.auth.dto.AuthResponse;
import ro.mycode.onlineshop.auth.dto.LoginRequest;
import ro.mycode.onlineshop.auth.dto.RegisterRequest;
import ro.mycode.onlineshop.auth.exceptions.EmailAlreadyUsedException;
import ro.mycode.onlineshop.auth.exceptions.InvalidCredentialsException;
import ro.mycode.onlineshop.auth.service.AuthService;
import ro.mycode.onlineshop.users.dto.UserResponse;
import ro.mycode.onlineshop.users.model.Role;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    private static final String REGISTER_JSON = """
            {"email": "ana@example.com", "password": "password-123", "fullName": "Ana Pop"}
            """;

    private static final String LOGIN_JSON = """
            {"email": "ana@example.com", "password": "password-123"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    private AuthResponse authResponse() {
        return new AuthResponse("jwt-token",
                new UserResponse(1L, "ana@example.com", "Ana Pop", Role.CUSTOMER, List.of("CART_MANAGE")));
    }

    @Test
    void registerReturns201WithTokenAndUser() throws Exception {
        // Arrange
        when(authService.register(any(RegisterRequest.class))).thenReturn(authResponse());

        // Act + Assert
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(REGISTER_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").value("jwt-token"))
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"));
    }

    @Test
    void registerReturns409WhenEmailIsUsed() throws Exception {
        // Arrange
        when(authService.register(any(RegisterRequest.class)))
                .thenThrow(new EmailAlreadyUsedException("ana@example.com"));

        // Act + Assert
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(REGISTER_JSON))
                .andExpect(status().isConflict());
    }

    @Test
    void registerReturns400WhenPasswordIsTooShortAndEmailInvalid() throws Exception {
        // Arrange
        String invalidJson = """
                {"email": "not-an-email", "password": "short", "fullName": "Ana"}
                """;

        // Act + Assert
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void loginReturns200WithToken() throws Exception {
        // Arrange
        when(authService.login(any(LoginRequest.class))).thenReturn(authResponse());

        // Act + Assert
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token"));
    }

    @Test
    void loginReturns401WhenCredentialsAreWrong() throws Exception {
        // Arrange
        when(authService.login(any(LoginRequest.class))).thenThrow(new InvalidCredentialsException());

        // Act + Assert
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid email or password"));
    }
}
