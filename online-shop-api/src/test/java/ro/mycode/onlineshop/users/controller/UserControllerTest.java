package ro.mycode.onlineshop.users.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ro.mycode.onlineshop.users.dto.UserResponse;
import ro.mycode.onlineshop.users.model.Role;
import ro.mycode.onlineshop.users.service.UserQueryService;

@WebMvcTest(UserController.class)
@AutoConfigureMockMvc(addFilters = false)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserQueryService userQueryService;

    @Test
    void meReturnsCurrentUser() throws Exception {
        // Arrange
        when(userQueryService.findByEmail("ana@example.com")).thenReturn(
                new UserResponse(1L, "ana@example.com", "Ana Pop", Role.CUSTOMER, List.of("CART_MANAGE")));

        // Act + Assert
        mockMvc.perform(get("/api/users/me").principal(new TestingAuthenticationToken("ana@example.com", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ana@example.com"))
                .andExpect(jsonPath("$.authorities[0]").value("CART_MANAGE"));
    }
}
